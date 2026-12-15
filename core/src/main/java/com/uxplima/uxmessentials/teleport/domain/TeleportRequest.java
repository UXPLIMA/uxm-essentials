package com.uxplima.uxmessentials.teleport.domain;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.domain.event.TeleportEvent;
import com.uxplima.uxmessentials.teleport.domain.event.TeleportRequestAccepted;
import com.uxplima.uxmessentials.teleport.domain.event.TeleportRequestCancelled;
import com.uxplima.uxmessentials.teleport.domain.event.TeleportRequestDenied;
import com.uxplima.uxmessentials.teleport.domain.event.TeleportRequestExpired;
import com.uxplima.uxmessentials.teleport.domain.event.TeleportRequested;

public final class TeleportRequest {

    private final RequestId id;
    private final PlayerRef requester;
    private final PlayerRef target;
    private final RequestDirection direction;
    private final Instant expiresAt;
    private final RequestState state;

    private TeleportRequest(
            RequestId id,
            PlayerRef requester,
            PlayerRef target,
            RequestDirection direction,
            Instant expiresAt,
            RequestState state) {
        this.id = id;
        this.requester = requester;
        this.target = target;
        this.direction = direction;
        this.expiresAt = expiresAt;
        this.state = state;
    }

    public static Transition open(
            PlayerRef requester, PlayerRef target, RequestDirection direction, Instant expiresAt) {
        return open(RequestId.random(), requester, target, direction, expiresAt);
    }

    public static Transition open(
            RequestId id, PlayerRef requester, PlayerRef target, RequestDirection direction, Instant expiresAt) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(expiresAt, "expiresAt");
        if (requester.equals(target)) {
            throw new IllegalArgumentException("a teleport request cannot target the requester");
        }
        TeleportRequest request =
                new TeleportRequest(id, requester, target, direction, expiresAt, RequestState.pending());
        return new Transition(request, new TeleportRequested(id, requester, target, direction, expiresAt));
    }

    public Transition accept(Instant now) {
        requirePendingAndFresh(now);
        return transition(state.accept(), new TeleportRequestAccepted(id, requester, target));
    }

    public Transition deny() {
        requirePending();
        return transition(state.deny(), new TeleportRequestDenied(id, requester, target));
    }

    public Transition cancel() {
        requirePending();
        return transition(state.cancel(), new TeleportRequestCancelled(id, requester, target));
    }

    public Transition expire(Instant now) {
        requirePending();
        if (!hasExpired(now)) {
            throw new IllegalStateException("request has not reached its TTL yet");
        }
        return transition(state.expire(), new TeleportRequestExpired(id, requester, target));
    }

    public boolean hasExpired(Instant now) {
        return !Objects.requireNonNull(now, "now").isBefore(expiresAt);
    }

    public RequestId id() {
        return id;
    }

    public PlayerRef requester() {
        return requester;
    }

    public PlayerRef target() {
        return target;
    }

    public RequestDirection direction() {
        return direction;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public RequestState.Phase phase() {
        return state.phase();
    }

    public PlayerRef mover() {
        return direction.mover(requester, target);
    }

    public PlayerRef anchor() {
        return direction.anchor(requester, target);
    }

    private void requirePending() {
        if (!state.isPending()) {
            throw new IllegalStateException("request is not pending, was " + state.phase());
        }
    }

    private void requirePendingAndFresh(Instant now) {
        requirePending();
        if (hasExpired(now)) {
            throw new IllegalStateException("request has already expired");
        }
    }

    private Transition transition(RequestState next, TeleportEvent event) {
        TeleportRequest moved = new TeleportRequest(id, requester, target, direction, expiresAt, next);
        return new Transition(moved, event);
    }

    public record Transition(TeleportRequest request, TeleportEvent event) {

        public Transition {
            Objects.requireNonNull(request, "request");
            Objects.requireNonNull(event, "event");
        }
    }
}
