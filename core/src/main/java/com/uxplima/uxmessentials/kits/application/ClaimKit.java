package com.uxplima.uxmessentials.kits.application;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import com.uxplima.uxmessentials.kits.application.port.KitActionRunner;
import com.uxplima.uxmessentials.kits.application.port.KitEconomy;
import com.uxplima.uxmessentials.kits.application.port.KitGranter;
import com.uxplima.uxmessentials.kits.application.port.KitRepository;
import com.uxplima.uxmessentials.kits.domain.KitAction;
import com.uxplima.uxmessentials.kits.domain.KitDefinition;
import com.uxplima.uxmessentials.kits.domain.KitError;
import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.kits.domain.KitsMessageKey;
import com.uxplima.uxmessentials.kits.domain.event.KitClaimed;
import com.uxplima.uxmessentials.kits.domain.event.KitClaiming;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.DomainGate;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.DurationText;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class ClaimKit {

    private final KitRepository repository;
    private final KitAccess access;
    private final KitGranter granter;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final Clock clock;
    private final Optional<KitEconomy> economy;
    private final Optional<KitActionRunner> actions;
    private final DomainGate gate;
    private final Logger log;

    public ClaimKit(
            KitRepository repository,
            KitAccess access,
            KitGranter granter,
            Notifier notifier,
            DomainEventPublisher events,
            Clock clock,
            Optional<KitEconomy> economy,
            Logger log) {
        this(repository, access, granter, notifier, events, clock, economy, Optional.empty(), log);
    }

    public ClaimKit(
            KitRepository repository,
            KitAccess access,
            KitGranter granter,
            Notifier notifier,
            DomainEventPublisher events,
            Clock clock,
            Optional<KitEconomy> economy,
            Optional<KitActionRunner> actions,
            Logger log) {
        this(repository, access, granter, notifier, events, clock, economy, actions, DomainGate.allowAll(), log);
    }

    public ClaimKit(
            KitRepository repository,
            KitAccess access,
            KitGranter granter,
            Notifier notifier,
            DomainEventPublisher events,
            Clock clock,
            Optional<KitEconomy> economy,
            Optional<KitActionRunner> actions,
            DomainGate gate,
            Logger log) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.access = Objects.requireNonNull(access, "access");
        this.granter = Objects.requireNonNull(granter, "granter");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.actions = Objects.requireNonNull(actions, "actions");
        this.gate = Objects.requireNonNull(gate, "gate");
        this.log = Objects.requireNonNull(log, "log");
    }

    public CompletableFuture<Result<Unit, KitError>> claim(PlayerRef who, KitId id) {
        return claimFor(who, who, id);
    }

    public CompletableFuture<Result<Unit, KitError>> claimFor(PlayerRef actor, PlayerRef recipient, KitId id) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(id, "id");
        Optional<KitDefinition> kit = repository.find(id);
        if (kit.isEmpty()) {
            notifier.send(actor, KitError.NOT_FOUND.messageKey(), Map.of("kit", id.value()));
            return CompletableFuture.completedFuture(Result.err(KitError.NOT_FOUND));
        }
        return admitAndGrant(actor, recipient, kit.get());
    }

    private CompletableFuture<Result<Unit, KitError>> admitAndGrant(
            PlayerRef actor, PlayerRef recipient, KitDefinition kit) {
        if (!kit.isAvailableAt(LocalDateTime.now(clock))) {
            return refused(actor, recipient, kit, KitError.UNAVAILABLE);
        }
        Result<Unit, KitError> gated = access.admissible(recipient, kit);
        if (gated.isErr()) {
            return refused(actor, recipient, kit, gated.errorOrThrow());
        }
        KitDefinition granted = access.resolveVariant(recipient, kit);
        if (deniesForFullInventory(recipient, granted)) {
            return refused(actor, recipient, kit, KitError.INVENTORY_FULL);
        }
        if (!gate.allows(new KitClaiming(kit.id(), recipient, actor))) {
            return refused(actor, recipient, kit, KitError.VETOED);
        }
        if (!access.claimsBeforeGrant(recipient, kit)) {
            return CompletableFuture.completedFuture(grantGuarded(actor, recipient, kit, granted, false));
        }
        return access.acquireOneTime(recipient, kit).<Result<Unit, KitError>>handle((won, failure) -> {
            if (failure != null) {
                KitError error =
                        unwrap(failure) instanceof CancellationException ? KitError.PLAYER_LEFT : KitError.LOADING;
                deny(actor, recipient, kit, error);
                return Result.err(error);
            }
            if (!Boolean.TRUE.equals(won)) {
                deny(actor, recipient, kit, KitError.ALREADY_CLAIMED);
                return Result.err(KitError.ALREADY_CLAIMED);
            }
            return grantGuarded(actor, recipient, kit, granted, true);
        });
    }

    private Result<Unit, KitError> grantGuarded(
            PlayerRef actor, PlayerRef recipient, KitDefinition kit, KitDefinition granted, boolean claimed) {
        try {
            return chargeAndGrant(actor, recipient, kit, granted, claimed);
        } catch (RuntimeException failure) {
            log.error("claiming the kit " + kit.id().value() + " for " + recipient.name() + " failed", failure);
            notifier.send(
                    actor, KitError.FAILED.messageKey(), Map.of("kit", kit.id().value()));
            return Result.err(KitError.FAILED);
        }
    }

    private Result<Unit, KitError> chargeAndGrant(
            PlayerRef actor, PlayerRef recipient, KitDefinition kit, KitDefinition granted, boolean claimed) {
        try {
            Result<Unit, KitError> charged = access.reserveAndCharge(recipient, kit);
            if (charged.isErr()) {
                giveBack(recipient, kit, claimed);
                deny(actor, recipient, kit, charged.errorOrThrow());
                return charged;
            }
            if (!granter.preGrant(recipient, granted)) {
                giveBack(recipient, kit, claimed);
                deny(actor, recipient, kit, KitError.CANCELLED);
                return Result.err(KitError.CANCELLED);
            }
        } catch (RuntimeException failure) {
            giveBack(recipient, kit, claimed);
            throw failure;
        }
        runActions(recipient, granted, beforeItems(granted));
        granter.grant(recipient, granted);
        runActions(recipient, granted, afterItems(granted));
        return completeClaim(actor, recipient, kit);
    }

    private void giveBack(PlayerRef recipient, KitDefinition kit, boolean claimed) {
        if (claimed) {
            access.releaseOneTime(recipient, kit);
        }
    }

    private CompletableFuture<Result<Unit, KitError>> refused(
            PlayerRef actor, PlayerRef recipient, KitDefinition kit, KitError error) {
        deny(actor, recipient, kit, error);
        return CompletableFuture.completedFuture(Result.err(error));
    }

    private static Throwable unwrap(Throwable failure) {
        Throwable cause = failure.getCause();
        return failure instanceof CompletionException && cause != null ? cause : failure;
    }

    private Result<Unit, KitError> completeClaim(PlayerRef actor, PlayerRef recipient, KitDefinition kit) {
        access.recordClaim(recipient, kit);
        if (economy.isPresent() && kit.claimMoney().compareTo(java.math.BigDecimal.ZERO) > 0) {
            economy.get().deposit(recipient, kit.claimMoney(), kit.claimMoneyCurrency());
        }
        events.publish(new KitClaimed(kit.id(), recipient, actor, clock.instant()));
        String shown = kit.display()
                .name()
                .map(name -> name.replaceAll("<[^>]*>", "").strip())
                .filter(name -> !name.isEmpty())
                .orElse(kit.id().value());
        notifier.send(recipient, KitsMessageKey.KIT_CLAIMED, Map.of("kit", shown));
        return Result.ok();
    }

    private boolean deniesForFullInventory(PlayerRef recipient, KitDefinition granted) {
        return granted.onFull() == com.uxplima.uxmessentials.kits.domain.KitFullPolicy.DENY
                && !granter.hasRoomFor(recipient, granted);
    }

    private void deny(PlayerRef actor, PlayerRef recipient, KitDefinition kit, KitError error) {
        Map<String, String> values = error == KitError.ON_COOLDOWN
                ? Map.of("kit", kit.id().value(), "time", DurationText.humanize(access.cooldownLeft(recipient, kit)))
                : Map.of("kit", kit.id().value());
        notifier.send(actor, error.messageKey(), values);
        runActions(recipient, kit, kit.denyActions());
    }

    private void runActions(PlayerRef who, KitDefinition kit, List<KitAction> toRun) {
        if (!toRun.isEmpty()) {
            actions.ifPresent(runner -> runner.run(who, kit, toRun));
        }
    }

    private static List<KitAction> beforeItems(KitDefinition kit) {
        return kit.claimActions().stream().filter(KitAction::beforeItems).toList();
    }

    private static List<KitAction> afterItems(KitDefinition kit) {
        return kit.claimActions().stream().filter(a -> !a.beforeItems()).toList();
    }
}
