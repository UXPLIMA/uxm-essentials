package com.uxplima.uxmessentials.teleport.domain;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public final class PendingTeleport {

    private static final float LOOK_TOLERANCE_DEGREES = 0.001f;

    private final PlayerRef player;
    private final TeleportKind kind;
    private final Position origin;
    private final Destination destination;
    private final WarmupCancelToggles toggles;
    private final boolean cancelled;

    private PendingTeleport(
            PlayerRef player,
            TeleportKind kind,
            Position origin,
            Destination destination,
            WarmupCancelToggles toggles,
            boolean cancelled) {
        this.player = player;
        this.kind = kind;
        this.origin = origin;
        this.destination = destination;
        this.toggles = toggles;
        this.cancelled = cancelled;
    }

    public static PendingTeleport arm(
            PlayerRef player,
            TeleportKind kind,
            Position origin,
            Destination destination,
            WarmupCancelToggles toggles) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(destination, "destination");
        Objects.requireNonNull(toggles, "toggles");
        return new PendingTeleport(player, kind, origin, destination, toggles, false);
    }

    public Outcome onMovement(Position to) {
        Objects.requireNonNull(to, "to");
        if (cancelled) {
            return Outcome.unchanged(this);
        }
        if (toggles.cancelOnMove() && !origin.sameBlock(to) && toggles.movePassesThreshold(origin.distanceTo(to))) {
            return Outcome.cancelled(markCancelled(), WarmupCancelReason.MOVED);
        }
        if (toggles.cancelOnRotate() && turned(to)) {
            return Outcome.cancelled(markCancelled(), WarmupCancelReason.ROTATED);
        }
        return Outcome.unchanged(this);
    }

    private boolean turned(Position to) {
        float yawDelta = Math.abs(((to.yaw() - origin.yaw()) % 360f + 540f) % 360f - 180f);
        float pitchDelta = Math.abs(to.pitch() - origin.pitch());
        return yawDelta > LOOK_TOLERANCE_DEGREES || pitchDelta > LOOK_TOLERANCE_DEGREES;
    }

    public Outcome onAction(WarmupCancelReason reason) {
        Objects.requireNonNull(reason, "reason");
        if (cancelled || !toggles.arms(reason)) {
            return Outcome.unchanged(this);
        }
        return Outcome.cancelled(markCancelled(), reason);
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public PlayerRef player() {
        return player;
    }

    public TeleportKind kind() {
        return kind;
    }

    public Position origin() {
        return origin;
    }

    public Destination destination() {
        return destination;
    }

    private PendingTeleport markCancelled() {
        return new PendingTeleport(player, kind, origin, destination, toggles, true);
    }

    public record Outcome(
            PendingTeleport state,
            @org.jspecify.annotations.Nullable WarmupCancelReason cancelReason) {

        public Outcome {
            Objects.requireNonNull(state, "state");
        }

        static Outcome unchanged(PendingTeleport state) {
            return new Outcome(state, null);
        }

        static Outcome cancelled(PendingTeleport state, WarmupCancelReason reason) {
            return new Outcome(state, Objects.requireNonNull(reason, "reason"));
        }

        public Optional<WarmupCancelReason> cancel() {
            return Optional.ofNullable(cancelReason);
        }

        public boolean didCancel() {
            return cancelReason != null;
        }
    }
}
