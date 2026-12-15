package com.uxplima.uxmessentials.teleport.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.hop.HopCharge;
import com.uxplima.uxmessentials.shared.application.hop.HopKind;
import com.uxplima.uxmessentials.shared.application.hop.HopNotice;
import com.uxplima.uxmessentials.shared.application.hop.HopNotices;
import com.uxplima.uxmessentials.shared.application.hop.HopResolution;
import com.uxplima.uxmessentials.shared.application.hop.HopResolver;
import com.uxplima.uxmessentials.shared.application.hop.HopSettlement;
import com.uxplima.uxmessentials.shared.application.hop.port.PendingHop;
import com.uxplima.uxmessentials.shared.application.port.PlayerLocator;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;
import com.uxplima.uxmessentials.teleport.application.port.RequestVisibility;
import com.uxplima.uxmessentials.teleport.application.port.TeleportExecutor;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.TeleportError;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;

public final class PlayerHopResolver implements HopResolver {

    private static final HopNotices REQUEST_NOTICES = noticesWith(SharedMessageKey.COMMON_HOP_BUSY);
    private static final HopNotices STAFF_NOTICES = noticesWith(SharedMessageKey.COMMON_HOP_BUSY_ORDERED);

    private final HopKind kind;
    private final TeleportEngine engine;
    private final TeleportExecutor executor;
    private final RequestVisibility visibility;
    private final PlayerLookup players;
    private final PlayerLocator locator;
    private final Scheduler scheduler;

    public PlayerHopResolver(
            HopKind kind,
            TeleportEngine engine,
            TeleportExecutor executor,
            RequestVisibility visibility,
            PlayerLookup players,
            PlayerLocator locator,
            Scheduler scheduler) {
        this.kind = Objects.requireNonNull(kind, "kind");
        if (kind != HopKind.PLAYER_REQUEST && kind != HopKind.PLAYER_STAFF) {
            throw new IllegalArgumentException("not a hop to a player: " + kind);
        }
        this.engine = Objects.requireNonNull(engine, "engine");
        this.executor = Objects.requireNonNull(executor, "executor");
        this.visibility = Objects.requireNonNull(visibility, "visibility");
        this.players = Objects.requireNonNull(players, "players");
        this.locator = Objects.requireNonNull(locator, "locator");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public HopKind kind() {
        return kind;
    }

    @Override
    public HopNotices notices() {
        return kind == HopKind.PLAYER_STAFF ? STAFF_NOTICES : REQUEST_NOTICES;
    }

    private static HopNotices noticesWith(MessageKey busy) {
        return new HopNotices(
                "player",
                Map.of(
                        HopNotice.SENDING, TeleportMessageKey.CROSS_SERVER_SENDING,
                        HopNotice.ARRIVED, TeleportMessageKey.CROSS_SERVER_ARRIVED,
                        HopNotice.TIMED_OUT, TeleportMessageKey.CROSS_SERVER_TIMED_OUT,
                        HopNotice.MISROUTED, TeleportMessageKey.CROSS_SERVER_MISROUTED,
                        HopNotice.FAILED, TeleportMessageKey.CROSS_SERVER_FAILED,
                        HopNotice.UNAVAILABLE, TeleportMessageKey.CROSS_SERVER_UNAVAILABLE,
                        HopNotice.BUSY, busy,
                        HopNotice.REFUNDED, TeleportMessageKey.CROSS_SERVER_REFUNDED));
    }

    @Override
    public String label(PendingHop hop) {
        return PlayerHops.anchorOf(hop.target()).map(PlayerRef::name).orElse(hop.target());
    }

    @Override
    public HopResolution resolve(PendingHop hop) {
        Optional<PlayerRef> anchor = PlayerHops.anchorOf(hop.target());
        String label = label(hop);
        if (anchor.isEmpty() || !players.isOnline(anchor.get().uuid()) || hidden(hop, anchor.get())) {
            return HopResolution.unreachable(label);
        }
        PlayerRef found = anchor.get();
        return HopResolution.landsAt(label, (who, onLanded, onMissed) -> land(who, found, onLanded, onMissed));
    }

    private void land(PlayerRef who, PlayerRef anchor, Runnable onLanded, Runnable onMissed) {
        scheduler.onEntity(
                anchor,
                () -> {
                    Optional<Position> standing = locator.locate(anchor);
                    if (standing.isEmpty()) {
                        onMissed.run();
                        return;
                    }
                    try {
                        scheduler.onEntity(who, () -> arrive(who, standing.get(), onLanded, onMissed), onMissed);
                    } catch (RuntimeException unscheduled) {
                        onMissed.run();
                    }
                },
                onMissed);
    }

    private boolean hidden(PendingHop hop, PlayerRef anchor) {
        int seeLevel = PlayerHops.seeLevelOf(hop.target());
        return seeLevel != RequestVisibility.SEES_EVERYONE
                && visibility.hides(anchor, new PlayerRef(hop.player(), anchor.name()), seeLevel);
    }

    private void arrive(PlayerRef who, Position standing, Runnable onLanded, Runnable onMissed) {
        if (kind == HopKind.PLAYER_STAFF) {
            executor.teleport(who, Destination.at(standing), TeleportKind.ADMIN, onLanded, onMissed);
            return;
        }
        Result<Unit, TeleportError> issued =
                engine.arriveImmediately(who, Destination.at(standing), TeleportKind.REQUEST, onLanded, onMissed);
        if (issued.isErr()) {
            onMissed.run();
        }
    }

    @Override
    public boolean refund(PlayerRef who, HopCharge charge) {
        return false;
    }

    @Override
    public boolean settle(PlayerRef who, HopSettlement settlement, HopCharge charge) {
        return false;
    }
}
