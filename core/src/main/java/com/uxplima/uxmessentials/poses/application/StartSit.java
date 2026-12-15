package com.uxplima.uxmessentials.poses.application;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.poses.application.port.PoseRegionGate;
import com.uxplima.uxmessentials.poses.application.port.SeatHandle;
import com.uxplima.uxmessentials.poses.application.port.SeatPort;
import com.uxplima.uxmessentials.poses.domain.PoseSession;
import com.uxplima.uxmessentials.poses.domain.PoseType;
import com.uxplima.uxmessentials.poses.domain.event.PoseStarted;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.PlayerLocator;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public final class StartSit {

    private final PoseSessions sessions;
    private final SeatPort seats;
    private final PoseRegionGate regionGate;
    private final PlayerLocator locator;
    private final DomainEventPublisher events;
    private final Clock clock;
    private final boolean sitEnabled;
    private final boolean returnToStart;
    private final PoseCooldown cooldown;

    public StartSit(
            PoseSessions sessions,
            SeatPort seats,
            PoseRegionGate regionGate,
            PlayerLocator locator,
            DomainEventPublisher events,
            Clock clock,
            boolean sitEnabled,
            boolean returnToStart,
            PoseCooldown cooldown) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.seats = Objects.requireNonNull(seats, "seats");
        this.regionGate = Objects.requireNonNull(regionGate, "regionGate");
        this.locator = Objects.requireNonNull(locator, "locator");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.sitEnabled = sitEnabled;
        this.returnToStart = returnToStart;
        this.cooldown = Objects.requireNonNull(cooldown, "cooldown");
    }

    public SitOutcome start(PlayerRef who, Position seat, float yaw, boolean inPlace) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(seat, "seat");
        if (!sitEnabled) {
            return SitOutcome.DISABLED;
        }
        if (!regionGate.canPose(who, seat, PoseType.SIT)) {
            return SitOutcome.DENIED_REGION;
        }
        if (sessions.isPosing(who)) {
            return SitOutcome.ALREADY_POSING;
        }
        if (cooldown.remaining(who).isPresent()) {
            return SitOutcome.ON_COOLDOWN;
        }
        seatAndRecord(who, seat, yaw, inPlace);
        cooldown.stamp(who);
        return SitOutcome.STARTED;
    }

    private void seatAndRecord(PlayerRef who, Position seat, float yaw, boolean inPlace) {
        SeatHandle handle = seats.spawnSeat(seat, yaw);
        seats.mount(who, handle);
        Position returnLocation = returnLocationFor(who, seat, inPlace);
        PoseSession session = new PoseSession(who, PoseType.SIT, returnLocation, handle.id(), null, clock.instant());
        sessions.start(session);
        events.publish(new PoseStarted(session));
    }

    private Position returnLocationFor(PlayerRef who, Position seat, boolean inPlace) {
        if (!returnToStart || inPlace) {
            return seat;
        }
        return locator.locate(who).orElse(seat);
    }

    public enum SitOutcome {
        STARTED,

        DISABLED,

        DENIED_REGION,

        ALREADY_POSING,

        ON_COOLDOWN
    }
}
