package com.uxplima.uxmessentials.warps.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletionStage;

import com.uxplima.uxmessentials.shared.application.PasswordAttempts;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.application.teleport.PaidTeleports;
import com.uxplima.uxmessentials.shared.application.teleport.PaidTeleports.Settlement;
import com.uxplima.uxmessentials.shared.application.teleport.TeleportOutcome;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.application.port.WarpSafetyChecker;
import com.uxplima.uxmessentials.warps.application.port.WarpTeleporter;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpCost;
import com.uxplima.uxmessentials.warps.domain.WarpError;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;
import org.jspecify.annotations.Nullable;

public final class UseWarp {

    static final String BYPASS_SAFETY = DestinationPermissions.WARP_BYPASS_SAFETY;

    private final WarpRepository repository;
    private final WarpAccess access;
    private final WarpTeleporter teleporter;
    private final Notifier notifier;
    private final WarpSafetyChecker safetyChecker;
    private final Permissions permissions;
    private final Scheduler scheduler;
    private final PlayerLookup players;
    private final WarpHops hops;
    private final PaidTeleports paid;
    private final PasswordAttempts passwordAttempts;
    private final Logger log;

    public UseWarp(
            WarpRepository repository,
            WarpAccess access,
            WarpTeleporter teleporter,
            Notifier notifier,
            WarpSafetyChecker safetyChecker,
            Permissions permissions,
            Scheduler scheduler,
            PlayerLookup players,
            WarpHops hops,
            PaidTeleports paid,
            PasswordAttempts passwordAttempts,
            Logger log) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.access = Objects.requireNonNull(access, "access");
        this.teleporter = Objects.requireNonNull(teleporter, "teleporter");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.safetyChecker = Objects.requireNonNull(safetyChecker, "safetyChecker");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.players = Objects.requireNonNull(players, "players");
        this.hops = Objects.requireNonNull(hops, "hops");
        this.paid = Objects.requireNonNull(paid, "paid");
        this.passwordAttempts = Objects.requireNonNull(passwordAttempts, "passwordAttempts");
        this.log = Objects.requireNonNull(log, "log");
    }

    public Result<Unit, WarpError> use(PlayerRef who, WarpName name) {
        return useFor(who, who, name, Optional.empty());
    }

    public Result<Unit, WarpError> use(PlayerRef who, WarpName name, String password) {
        return useFor(who, who, name, Optional.of(password));
    }

    public Result<Unit, WarpError> useFor(PlayerRef actor, PlayerRef recipient, WarpName name) {
        return useFor(actor, recipient, name, Optional.empty());
    }

    public Result<Unit, WarpError> useFor(
            PlayerRef actor, PlayerRef recipient, WarpName name, Optional<String> password) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(name, "name");
        Optional<Warp> warp = repository.find(name);
        if (warp.isEmpty()) {
            notifier.send(actor, WarpError.NOT_FOUND.messageKey(), Map.of("warp", name.value()));
            return Result.err(WarpError.NOT_FOUND);
        }
        return admitAndGo(actor, recipient, warp.get(), password);
    }

    private Result<Unit, WarpError> admitAndGo(
            PlayerRef actor, PlayerRef recipient, Warp warp, Optional<String> enteredPassword) {
        Map<String, String> placeholders = Map.of("warp", warp.name().value());
        WarpError refusal = refusal(recipient, warp, enteredPassword);
        if (refusal != null) {
            notifier.send(actor, refusal.messageKey(), placeholders);
            return Result.err(refusal);
        }
        if (hops.routes(warp)) {
            return dispatchRemote(actor, recipient, warp);
        }
        if (!teleporter.admits(recipient, warp)) {
            return teleportRefused(actor, recipient, warp);
        }
        Result<Optional<WarpCost>, WarpError> charged = takeCharge(actor, recipient, warp);
        if (charged.isErr()) {
            return Result.err(charged.errorOrThrow());
        }
        Optional<Settlement> settlement = charged.orElseThrow().map(cost -> settlementFor(recipient, warp, cost));
        try {
            tellSent(actor, recipient, warp);
            notifier.send(recipient, WarpsMessageKey.WARP_TELEPORTING, placeholders);
            Warp updated = warp.incrementedVisitors();
            countVisit(updated);
            CompletionStage<TeleportOutcome> outcome = teleporter.teleportTo(recipient, updated);
            settlement.ifPresent(open -> open.follow(outcome));
        } catch (RuntimeException failure) {
            settlement.ifPresent(Settlement::refuse);
            throw failure;
        }
        return Result.ok();
    }

    private void countVisit(Warp updated) {
        try {
            scheduler.async(() -> repository.save(updated));
        } catch (RuntimeException refused) {
            log.warn(
                    "event=warp_visit_not_counted warp={} reason={}",
                    updated.name().value(),
                    refused.toString());
        }
    }

    private Settlement settlementFor(PlayerRef recipient, Warp warp, WarpCost cost) {
        return paid.open(
                PaidTeleports.subject("warp", warp.name().value(), recipient, cost.amount(), cost.currencyId()),
                () -> access.refund(recipient, cost),
                () -> notifier.send(
                        recipient,
                        WarpsMessageKey.WARP_CROSS_SERVER_REFUNDED,
                        Map.of("warp", warp.name().value())));
    }

    private Result<Unit, WarpError> dispatchRemote(PlayerRef actor, PlayerRef recipient, Warp warp) {
        try {
            scheduler.async(() -> sendRemote(actor, recipient, warp));
            return Result.ok();
        } catch (RuntimeException refused) {
            notifier.send(
                    recipient,
                    WarpsMessageKey.WARP_CROSS_SERVER_UNAVAILABLE,
                    Map.of(
                            "warp",
                            warp.name().value(),
                            "server",
                            warp.knownServer().orElse("")));
            return Result.err(WarpError.TELEPORT_REFUSED);
        }
    }

    private void sendRemote(PlayerRef actor, PlayerRef recipient, Warp warp) {
        if (!players.isOnline(recipient.uuid())) {
            return;
        }
        if (!hops.admit(recipient, warp)) {
            teleportRefused(actor, recipient, warp);
            return;
        }
        Result<Optional<WarpCost>, WarpError> charged = charge(actor, recipient, warp);
        if (charged.isOk()) {
            hops.send(recipient, warp, charged.orElseThrow());
        }
    }

    private Result<Optional<WarpCost>, WarpError> charge(PlayerRef actor, PlayerRef recipient, Warp warp) {
        Result<Optional<WarpCost>, WarpError> charged = takeCharge(actor, recipient, warp);
        if (charged.isOk()) {
            tellSent(actor, recipient, warp);
        }
        return charged;
    }

    private Result<Optional<WarpCost>, WarpError> takeCharge(PlayerRef actor, PlayerRef recipient, Warp warp) {
        Result<Optional<WarpCost>, WarpError> charged = access.charge(recipient, warp);
        if (charged.isErr()) {
            notifier.send(
                    actor,
                    charged.errorOrThrow().messageKey(),
                    Map.of("warp", warp.name().value()));
        }
        return charged;
    }

    private void tellSent(PlayerRef actor, PlayerRef recipient, Warp warp) {
        if (!actor.uuid().equals(recipient.uuid())) {
            notifier.send(
                    actor, WarpsMessageKey.WARP_SENT, Map.of("warp", warp.name().value(), "player", recipient.name()));
        }
    }

    private Result<Unit, WarpError> teleportRefused(PlayerRef actor, PlayerRef recipient, Warp warp) {
        if (!actor.uuid().equals(recipient.uuid())) {
            notifier.send(
                    actor,
                    WarpsMessageKey.WARP_SENT_REFUSED,
                    Map.of("warp", warp.name().value(), "player", recipient.name()));
        }
        return Result.err(WarpError.TELEPORT_REFUSED);
    }

    private @Nullable WarpError passwordStep(PlayerRef recipient, Warp warp, Optional<String> entered) {
        if (warp.password().isEmpty() || permissions.has(recipient, DestinationPermissions.WARP_BYPASS_PASSWORD)) {
            return null;
        }
        String key = "warp:" + warp.name().value();
        if (passwordAttempts.reserve(recipient.uuid(), key).isPresent()) {
            return WarpError.RATE_LIMITED;
        }
        if (entered.equals(warp.password())) {
            passwordAttempts.succeeded(recipient.uuid(), key);
            return null;
        }
        return WarpError.WRONG_PASSWORD;
    }

    private @Nullable WarpError refusal(PlayerRef recipient, Warp warp, Optional<String> enteredPassword) {
        if (!access.permits(recipient, warp)) {
            return WarpError.NO_PERMISSION;
        }
        if (warp.isLocked() && !permissions.has(recipient, DestinationPermissions.WARP_BYPASS_LOCK)) {
            return WarpError.LOCKED;
        }
        WarpError password = passwordStep(recipient, warp, enteredPassword);
        if (password != null) {
            return password;
        }
        if (!hops.routes(warp)
                && !safetyChecker.isSafe(warp.location())
                && !permissions.has(recipient, BYPASS_SAFETY)) {
            return WarpError.UNSAFE_LOCATION;
        }
        return null;
    }
}
