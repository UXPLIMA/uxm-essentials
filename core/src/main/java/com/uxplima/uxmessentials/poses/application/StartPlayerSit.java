package com.uxplima.uxmessentials.poses.application;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.poses.application.port.PlayerSitPreferences;
import com.uxplima.uxmessentials.poses.application.port.PoseRegionGate;
import com.uxplima.uxmessentials.poses.application.port.SeatPort;
import com.uxplima.uxmessentials.poses.domain.PoseSession;
import com.uxplima.uxmessentials.poses.domain.PoseType;
import com.uxplima.uxmessentials.poses.domain.event.PoseStarted;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.PlayerLocator;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public final class StartPlayerSit {

    private static final String NO_SEAT_HANDLE = "player-sit";

    private final PoseSessions sessions;
    private final SeatPort seats;
    private final PlayerSitPreferences preferences;
    private final PoseRegionGate regionGate;
    private final PlayerLocator locator;
    private final DomainEventPublisher events;
    private final Clock clock;
    private final boolean playerSitEnabled;
    private final PoseCooldown cooldown;

    public StartPlayerSit(
            PoseSessions sessions,
            SeatPort seats,
            PlayerSitPreferences preferences,
            PoseRegionGate regionGate,
            PlayerLocator locator,
            DomainEventPublisher events,
            Clock clock,
            boolean playerSitEnabled,
            PoseCooldown cooldown) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.seats = Objects.requireNonNull(seats, "seats");
        this.preferences = Objects.requireNonNull(preferences, "preferences");
        this.regionGate = Objects.requireNonNull(regionGate, "regionGate");
        this.locator = Objects.requireNonNull(locator, "locator");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.playerSitEnabled = playerSitEnabled;
        this.cooldown = Objects.requireNonNull(cooldown, "cooldown");
    }

    public PlayerSitOutcome start(PlayerRef who, PlayerRef target) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(target, "target");
        if (!playerSitEnabled) {
            return PlayerSitOutcome.DISABLED;
        }
        if (who.equals(target)) {
            return PlayerSitOutcome.SELF;
        }
        if (sessions.isPosing(who)) {
            return PlayerSitOutcome.ALREADY_POSING;
        }
        if (!preferences.allowsSitting(target)) {
            return PlayerSitOutcome.TARGET_REFUSES;
        }
        Position at = locator.locate(who)
                .orElseThrow(() -> new IllegalStateException("cannot player-sit an unlocatable rider: " + who.uuid()));
        if (!regionGate.canPose(who, at, PoseType.PLAYER_SIT)) {
            return PlayerSitOutcome.DENIED_REGION;
        }
        if (cooldown.remaining(who).isPresent()) {
            return PlayerSitOutcome.ON_COOLDOWN;
        }
        mountAndRecord(who, target, at);
        cooldown.stamp(who);
        return PlayerSitOutcome.STARTED;
    }

    private void mountAndRecord(PlayerRef who, PlayerRef target, Position returnLocation) {
        seats.mountOnPlayer(who, target);
        PoseSession session =
                new PoseSession(who, PoseType.PLAYER_SIT, returnLocation, NO_SEAT_HANDLE, target, clock.instant());
        sessions.start(session);
        events.publish(new PoseStarted(session));
    }

    public enum PlayerSitOutcome {
        STARTED,

        DISABLED,

        DENIED_REGION,

        TARGET_REFUSES,

        ALREADY_POSING,

        SELF,

        ON_COOLDOWN
    }
}
