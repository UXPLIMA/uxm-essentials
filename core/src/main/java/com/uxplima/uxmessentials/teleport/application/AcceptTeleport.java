package com.uxplima.uxmessentials.teleport.application;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.teleport.application.port.RequestRegistry;
import com.uxplima.uxmessentials.teleport.domain.CooldownStartPhase;
import com.uxplima.uxmessentials.teleport.domain.Destination;
import com.uxplima.uxmessentials.teleport.domain.TeleportError;
import com.uxplima.uxmessentials.teleport.domain.TeleportKind;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import com.uxplima.uxmessentials.teleport.domain.TeleportRequest;
import com.uxplima.uxmessentials.teleport.domain.TeleportRequest.Transition;

public final class AcceptTeleport {

    private final RequestRegistry requests;
    private final TeleportEngine engine;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final Clock clock;
    private final RemoteRequests remote;

    public AcceptTeleport(
            RequestRegistry requests,
            TeleportEngine engine,
            Notifier notifier,
            DomainEventPublisher events,
            Clock clock) {
        this(requests, engine, notifier, events, clock, RemoteRequests.NONE);
    }

    public AcceptTeleport(
            RequestRegistry requests,
            TeleportEngine engine,
            Notifier notifier,
            DomainEventPublisher events,
            Clock clock,
            RemoteRequests remote) {
        this.remote = Objects.requireNonNull(remote, "remote");
        this.requests = Objects.requireNonNull(requests, "requests");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Result<Unit, TeleportError> accept(PlayerRef target, Position anchorPosition) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(anchorPosition, "anchorPosition");
        Instant now = clock.instant();
        Optional<TeleportRequest> pending = oldestPending(target, now);
        if (pending.isEmpty()) {
            return noPending(target);
        }
        TeleportRequest request = pending.get();
        Transition accepted = request.accept(now);
        finish(accepted);
        if (remote.isRemote(request.id())) {
            remote.accepted(accepted.request());
            return Result.ok();
        }
        return beginMoverWarmup(accepted.request(), anchorPosition);
    }

    public Result<Unit, TeleportError> deny(PlayerRef target) {
        Objects.requireNonNull(target, "target");
        Optional<TeleportRequest> pending = oldestPending(target, clock.instant());
        if (pending.isEmpty()) {
            return noPending(target);
        }
        TeleportRequest request = pending.get();
        Transition denied = request.deny();
        finish(denied);
        notifier.send(
                target,
                TeleportMessageKey.TPA_DENIED,
                Map.of("player", request.requester().name()));
        if (remote.isRemote(request.id())) {
            remote.denied(denied.request());
        } else {
            notifier.send(request.requester(), TeleportMessageKey.TPA_DENIED_REMOTE, Map.of("player", target.name()));
        }
        return Result.ok();
    }

    public Result<Unit, TeleportError> cancel(PlayerRef requester) {
        Objects.requireNonNull(requester, "requester");
        Optional<TeleportRequest> outgoing = requests.outgoing(requester);
        if (outgoing.isEmpty()) {
            return remote.cancelOutgoing(requester) ? Result.ok() : noPending(requester);
        }
        TeleportRequest request = outgoing.get();
        finish(request.cancel());
        notifier.send(
                requester,
                TeleportMessageKey.TPA_CANCELLED,
                Map.of("player", request.target().name()));
        return Result.ok();
    }

    public void expireIfDue(TeleportRequest request) {
        Objects.requireNonNull(request, "request");
        expireIfDue(request, clock.instant());
    }

    private void expireIfDue(TeleportRequest request, Instant now) {
        if (!request.hasExpired(now)
                || request.phase() != com.uxplima.uxmessentials.teleport.domain.RequestState.Phase.PENDING) {
            return;
        }
        Transition expired = request.expire(now);
        finish(expired);
        if (remote.isRemote(request.id())) {
            notifier.send(
                    request.target(),
                    TeleportMessageKey.TPA_EXPIRED,
                    Map.of("player", request.requester().name()));
            remote.expired(expired.request());
            return;
        }
        notifier.send(
                request.requester(),
                TeleportMessageKey.TPA_EXPIRED,
                Map.of("player", request.target().name()));
        notifier.send(
                request.target(),
                TeleportMessageKey.TPA_EXPIRED,
                Map.of("player", request.requester().name()));
    }

    private Result<Unit, TeleportError> beginMoverWarmup(TeleportRequest request, Position anchorPosition) {
        PlayerRef mover = request.mover();
        PlayerRef requester = request.requester();
        Map<String, String> acceptor = Map.of("player", request.target().name());
        boolean requesterMoves = mover.equals(requester);
        if (requesterMoves) {
            notifier.send(requester, TeleportMessageKey.TPA_ACCEPTED, acceptor);
        }
        Result<Unit, TeleportError> admitted = engine.gateAcceptedRequest(mover);
        if (admitted.isErr()) {
            if (!requesterMoves) {
                notifier.send(requester, TeleportMessageKey.TPA_MOVER_REFUSED, acceptor);
            }
            return admitted;
        }
        if (!requesterMoves) {
            notifier.send(requester, TeleportMessageKey.TPA_ACCEPTED, acceptor);
        }
        engine.stampForPhase(mover, CooldownStartPhase.ACCEPT);
        Destination destination = Destination.following(request.anchor(), anchorPosition);
        engine.beginGatedWarmup(mover, destination, TeleportKind.REQUEST);
        return Result.ok();
    }

    private Result<Unit, TeleportError> noPending(PlayerRef invoker) {
        notifier.send(invoker, TeleportError.NO_PENDING_REQUEST.messageKey());
        return Result.err(TeleportError.NO_PENDING_REQUEST);
    }

    private void finish(Transition transition) {
        requests.remove(transition.request().id());
        events.publish(transition.event());
    }

    private Optional<TeleportRequest> oldestPending(PlayerRef target, Instant now) {
        for (TeleportRequest request : requests.pendingFor(target)) {
            if (!request.hasExpired(now)) {
                return Optional.of(request);
            }
            expireIfDue(request, now);
        }
        return Optional.empty();
    }
}
