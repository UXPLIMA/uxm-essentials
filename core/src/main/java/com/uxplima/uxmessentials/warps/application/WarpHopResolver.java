package com.uxplima.uxmessentials.warps.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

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
import com.uxplima.uxmessentials.shared.application.port.Permissions;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmessentials.warps.application.port.WarpEconomy;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.application.port.WarpSafetyChecker;
import com.uxplima.uxmessentials.warps.application.port.WarpTeleporter;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpError;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;

public final class WarpHopResolver implements HopResolver {

    private static final HopNotices NOTICES = new HopNotices(
            "warp",
            Map.of(
                    HopNotice.SENDING, WarpsMessageKey.WARP_CROSS_SERVER_SENDING,
                    HopNotice.ARRIVED, WarpsMessageKey.WARP_CROSS_SERVER_ARRIVED,
                    HopNotice.TIMED_OUT, WarpsMessageKey.WARP_CROSS_SERVER_TIMED_OUT,
                    HopNotice.MISROUTED, WarpsMessageKey.WARP_CROSS_SERVER_MISROUTED,
                    HopNotice.FAILED, WarpsMessageKey.WARP_CROSS_SERVER_FAILED,
                    HopNotice.UNAVAILABLE, WarpsMessageKey.WARP_CROSS_SERVER_UNAVAILABLE,
                    HopNotice.BUSY, SharedMessageKey.COMMON_HOP_BUSY,
                    HopNotice.REFUNDED, WarpsMessageKey.WARP_CROSS_SERVER_REFUNDED));

    private final WarpRepository repository;
    private final WarpTeleporter teleporter;
    private final Optional<WarpEconomy> economy;
    private final WarpSafetyChecker safety;
    private final Permissions permissions;
    private final Notifier notifier;
    private final Scheduler scheduler;
    private final String localServer;

    public WarpHopResolver(
            WarpRepository repository,
            WarpTeleporter teleporter,
            Optional<WarpEconomy> economy,
            WarpSafetyChecker safety,
            Permissions permissions,
            Notifier notifier,
            Scheduler scheduler,
            String localServer) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.teleporter = Objects.requireNonNull(teleporter, "teleporter");
        this.economy = Objects.requireNonNull(economy, "economy");
        this.safety = Objects.requireNonNull(safety, "safety");
        this.permissions = Objects.requireNonNull(permissions, "permissions");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.localServer = Objects.requireNonNull(localServer, "localServer");
    }

    @Override
    public HopKind kind() {
        return HopKind.WARP;
    }

    @Override
    public HopNotices notices() {
        return NOTICES;
    }

    @Override
    public String label(PendingHop hop) {
        return hop.target();
    }

    @Override
    public HopResolution resolve(PendingHop hop) {
        Optional<Warp> found = repository.find(WarpName.of(hop.target()));
        if (found.isEmpty() || !isHere(found.get())) {
            return HopResolution.unreachable(hop.target());
        }
        Warp warp = found.get();
        return HopResolution.landsAt(
                warp.name().value(), (who, onLanded, onMissed) -> land(who, warp, onLanded, onMissed));
    }

    private void land(PlayerRef who, Warp warp, Runnable onLanded, Runnable onMissed) {
        Runnable judge = () -> {
            boolean safe = isSafe(warp);
            scheduler.onEntity(
                    who,
                    HopLanding.missOnFailure(() -> arriveIfAllowed(who, warp, safe, onLanded, onMissed), onMissed),
                    onMissed);
        };
        scheduler.onRegion(warp.location(), HopLanding.missOnFailure(judge, onMissed), onMissed);
    }

    private void arriveIfAllowed(PlayerRef who, Warp warp, boolean safe, Runnable onLanded, Runnable onMissed) {
        if (!safe && !permissions.has(who, UseWarp.BYPASS_SAFETY)) {
            notifier.send(
                    who,
                    WarpError.UNSAFE_LOCATION.messageKey(),
                    Map.of("warp", warp.name().value()));
            onMissed.run();
            return;
        }
        Runnable landed = () -> {
            onLanded.run();
            countVisit(warp.name());
        };
        teleporter.arrive(who, warp, landed, onMissed);
    }

    private boolean isSafe(Warp warp) {
        try {
            return safety.isSafe(warp.location());
        } catch (RuntimeException unreadable) {
            return false;
        }
    }

    private boolean countVisit(WarpName name) {
        try {
            scheduler.async(() -> repository.find(name).ifPresent(warp -> repository.save(warp.incrementedVisitors())));
            return true;
        } catch (RuntimeException refused) {
            return false;
        }
    }

    @Override
    public boolean refund(PlayerRef who, HopCharge charge) {
        return economy.isPresent() && economy.get().refund(who, charge.amount(), charge.currencyId());
    }

    @Override
    public boolean settle(PlayerRef who, HopSettlement settlement, HopCharge charge) {
        return false;
    }

    private boolean isHere(Warp warp) {
        return warp.knownServer().map(localServer::equals).orElse(false);
    }
}
