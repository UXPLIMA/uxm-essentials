package com.uxplima.uxmessentials.playerwarps.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpEconomy;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpTeleporter;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.WarpStatus;
import com.uxplima.uxmessentials.shared.application.hop.HopCharge;
import com.uxplima.uxmessentials.shared.application.hop.HopKind;
import com.uxplima.uxmessentials.shared.application.hop.HopLanding;
import com.uxplima.uxmessentials.shared.application.hop.HopNotice;
import com.uxplima.uxmessentials.shared.application.hop.HopNotices;
import com.uxplima.uxmessentials.shared.application.hop.HopResolution;
import com.uxplima.uxmessentials.shared.application.hop.HopResolver;
import com.uxplima.uxmessentials.shared.application.hop.HopSettlement;
import com.uxplima.uxmessentials.shared.application.hop.port.PendingHop;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.permission.DestinationPermissions;
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmessentials.warps.application.port.WarpSafetyChecker;

public final class PlayerWarpHopResolver implements HopResolver {

    private static final HopNotices NOTICES = new HopNotices(
            "warp",
            Map.of(
                    HopNotice.SENDING, PlayerwarpsMessageKey.PWARP_CROSS_SERVER_SENDING,
                    HopNotice.ARRIVED, PlayerwarpsMessageKey.PWARP_CROSS_SERVER_ARRIVED,
                    HopNotice.TIMED_OUT, PlayerwarpsMessageKey.PWARP_CROSS_SERVER_TIMED_OUT,
                    HopNotice.MISROUTED, PlayerwarpsMessageKey.PWARP_CROSS_SERVER_MISROUTED,
                    HopNotice.FAILED, PlayerwarpsMessageKey.PWARP_CROSS_SERVER_FAILED,
                    HopNotice.UNAVAILABLE, PlayerwarpsMessageKey.PWARP_CROSS_SERVER_UNAVAILABLE,
                    HopNotice.BUSY, SharedMessageKey.COMMON_HOP_BUSY,
                    HopNotice.REFUNDED, PlayerwarpsMessageKey.PWARP_CROSS_SERVER_REFUNDED));

    private final PlayerWarpRepository repository;
    private final PlayerWarpTeleporter teleporter;
    private final Optional<PlayerWarpEconomy> economy;
    private final WarpSafetyChecker safety;
    private final Permissions permissions;
    private final Notifier notifier;
    private final Scheduler scheduler;
    private final String localServerId;

    public PlayerWarpHopResolver(
            PlayerWarpRepository repository,
            PlayerWarpTeleporter teleporter,
            Optional<PlayerWarpEconomy> economy,
            WarpSafetyChecker safety,
            Permissions permissions,
            Notifier notifier,
            Scheduler scheduler,
            String localServerId) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.teleporter = Objects.requireNonNull(teleporter, "teleporter");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.safety = Objects.requireNonNull(safety, "safety");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.localServerId = Objects.requireNonNull(localServerId, "localServerId");
    }

    @Override
    public HopKind kind() {
        return HopKind.PLAYER_WARP;
    }

    @Override
    public HopNotices notices() {
        return NOTICES;
    }

    @Override
    public String label(PendingHop hop) {
        return label(repository.findById(warpOf(hop.target())), hop);
    }

    @Override
    public HopResolution resolve(PendingHop hop) {
        Optional<PlayerWarp> resolved = repository.findById(warpOf(hop.target()));
        if (!isArrivable(resolved)) {
            return HopResolution.unreachable(label(resolved, hop));
        }
        PlayerWarp warp = resolved.orElseThrow();
        return HopResolution.landsAt(
                warp.name().value(), (who, onLanded, onMissed) -> land(who, warp, onLanded, onMissed));
    }

    private void land(PlayerRef who, PlayerWarp warp, Runnable onLanded, Runnable onMissed) {
        Runnable judge = () -> {
            boolean safe = isSafe(warp);
            scheduler.onEntity(
                    who,
                    HopLanding.missOnFailure(() -> arriveIfAllowed(who, warp, safe, onLanded, onMissed), onMissed),
                    onMissed);
        };
        scheduler.onRegion(warp.location(), HopLanding.missOnFailure(judge, onMissed), onMissed);
    }

    private void arriveIfAllowed(PlayerRef who, PlayerWarp warp, boolean safe, Runnable onLanded, Runnable onMissed) {
        if (!safe && !permissions.has(who, DestinationPermissions.PWARP_BYPASS_SAFETY)) {
            notifier.send(
                    who,
                    PlayerWarpError.UNSAFE_LOCATION.messageKey(),
                    Map.of("warp", warp.name().value()));
            onMissed.run();
            return;
        }
        teleporter.arrive(who, warp, onLanded, onMissed);
    }

    private boolean isSafe(PlayerWarp warp) {
        try {
            return safety.isSafe(warp.location());
        } catch (RuntimeException unreadable) {
            return false;
        }
    }

    @Override
    public boolean refund(PlayerRef who, HopCharge charge) {
        return economy.isPresent()
                && economy.get()
                        .refund(who, charge.amount(), charge.currencyId())
                        .isOk();
    }

    @Override
    public boolean settle(PlayerRef who, HopSettlement settlement, HopCharge charge) {
        return economy.isPresent()
                && economy.get()
                        .accrue(warpOf(settlement.payee()), charge.amount(), charge.currencyId())
                        .isOk();
    }

    private boolean isArrivable(Optional<PlayerWarp> warp) {
        return warp.filter(w -> w.status() == WarpStatus.ACTIVE)
                .flatMap(PlayerWarp::serverId)
                .map(localServerId::equals)
                .orElse(false);
    }

    private static String label(Optional<PlayerWarp> warp, PendingHop hop) {
        return warp.map(w -> w.name().value()).orElse("#" + hop.target());
    }

    private static PlayerWarpId warpOf(String reference) {
        return PlayerWarpId.of(Long.parseLong(reference));
    }
}
