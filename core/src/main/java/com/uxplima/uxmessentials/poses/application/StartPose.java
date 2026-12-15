package com.uxplima.uxmessentials.poses.application;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.poses.application.port.PosePort;
import com.uxplima.uxmessentials.poses.application.port.PoseRegionGate;
import com.uxplima.uxmessentials.poses.application.port.SeatHandle;
import com.uxplima.uxmessentials.poses.application.port.SeatPort;
import com.uxplima.uxmessentials.poses.application.port.Snores;
import com.uxplima.uxmessentials.poses.domain.PoseSession;
import com.uxplima.uxmessentials.poses.domain.PoseType;
import com.uxplima.uxmessentials.poses.domain.event.PoseStarted;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public final class StartPose {

    private final PoseSessions sessions;
    private final SeatPort seats;
    private final PoseRegionGate regionGate;
    private final PosePort poses;
    private final Snores snores;
    private final DomainEventPublisher events;
    private final Clock clock;
    private final boolean layEnabled;
    private final boolean bellyflopEnabled;
    private final boolean spinEnabled;
    private final boolean snoreEnabled;
    private final PoseCooldown cooldown;

    public StartPose(
            PoseSessions sessions,
            SeatPort seats,
            PoseRegionGate regionGate,
            PosePort poses,
            Snores snores,
            DomainEventPublisher events,
            Clock clock,
            boolean layEnabled,
            boolean bellyflopEnabled,
            boolean spinEnabled,
            boolean snoreEnabled,
            PoseCooldown cooldown) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.seats = Objects.requireNonNull(seats, "seats");
        this.regionGate = Objects.requireNonNull(regionGate, "regionGate");
        this.poses = Objects.requireNonNull(poses, "poses");
        this.snores = Objects.requireNonNull(snores, "snores");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.layEnabled = layEnabled;
        this.bellyflopEnabled = bellyflopEnabled;
        this.spinEnabled = spinEnabled;
        this.snoreEnabled = snoreEnabled;
        this.cooldown = Objects.requireNonNull(cooldown, "cooldown");
    }

    public PoseOutcome start(PlayerRef who, PoseType pose, Position at, float yaw) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(pose, "pose");
        Objects.requireNonNull(at, "at");
        if (!featureEnabled(pose)) {
            return PoseOutcome.DISABLED;
        }
        if (!regionGate.canPose(who, at, pose)) {
            return PoseOutcome.DENIED_REGION;
        }
        if (sessions.isPosing(who)) {
            return PoseOutcome.ALREADY_POSING;
        }
        if (cooldown.remaining(who).isPresent()) {
            return PoseOutcome.ON_COOLDOWN;
        }
        anchorAndRecord(who, pose, at, yaw);
        cooldown.stamp(who);
        return PoseOutcome.STARTED;
    }

    private void anchorAndRecord(PlayerRef who, PoseType pose, Position at, float yaw) {
        SeatHandle handle = seats.spawnSeat(at, yaw);
        seats.mount(who, handle);
        poses.applyPose(who, pose);
        if (pose == PoseType.LAY && snoreEnabled) {
            snores.startSnoring(who);
        }
        PoseSession session = new PoseSession(who, pose, at, handle.id(), null, clock.instant());
        sessions.start(session);
        events.publish(new PoseStarted(session));
    }

    private boolean featureEnabled(PoseType pose) {
        return switch (pose) {
            case LAY -> layEnabled;
            case BELLYFLOP -> bellyflopEnabled;
            case SPIN -> spinEnabled;
            default -> throw new IllegalArgumentException("StartPose handles only the free poses, not " + pose);
        };
    }

    public enum PoseOutcome {
        STARTED,

        DISABLED,

        DENIED_REGION,

        ALREADY_POSING,

        ON_COOLDOWN
    }
}
