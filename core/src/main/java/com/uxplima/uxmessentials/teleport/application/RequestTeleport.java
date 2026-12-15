package com.uxplima.uxmessentials.teleport.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.RequestIgnores;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.teleport.application.port.CombatGate;
import com.uxplima.uxmessentials.teleport.application.port.JailGate;
import com.uxplima.uxmessentials.teleport.application.port.RequestRegistry;
import com.uxplima.uxmessentials.teleport.application.port.TeleportFlags;
import com.uxplima.uxmessentials.teleport.domain.CooldownStartPhase;
import com.uxplima.uxmessentials.teleport.domain.RequestDirection;
import com.uxplima.uxmessentials.teleport.domain.RequestId;
import com.uxplima.uxmessentials.teleport.domain.TeleportError;
import com.uxplima.uxmessentials.teleport.domain.TeleportMessageKey;
import com.uxplima.uxmessentials.teleport.domain.TeleportRequest;
import com.uxplima.uxmessentials.teleport.domain.TeleportRequest.Transition;

public final class RequestTeleport {

    private final RequestIgnores ignores;
    private final RequestRegistry requests;
    private final TeleportFlags flags;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final TeleportSettings settings;
    private final JailGate jail;
    private final CombatGate combat;
    private final TeleportEngine engine;
    private final Clock clock;

    public RequestTeleport(
            RequestRegistry requests,
            TeleportFlags flags,
            Notifier notifier,
            DomainEventPublisher events,
            TeleportSettings settings,
            JailGate jail,
            TeleportEngine engine,
            Clock clock) {
        this(requests, flags, notifier, events, settings, jail, CombatGate.NEVER, engine, clock);
    }

    public RequestTeleport(
            RequestRegistry requests,
            TeleportFlags flags,
            Notifier notifier,
            DomainEventPublisher events,
            TeleportSettings settings,
            JailGate jail,
            CombatGate combat,
            TeleportEngine engine,
            Clock clock) {
        this(requests, flags, notifier, events, settings, jail, combat, RequestIgnores.NONE, engine, clock);
    }

    public RequestTeleport(
            RequestRegistry requests,
            TeleportFlags flags,
            Notifier notifier,
            DomainEventPublisher events,
            TeleportSettings settings,
            JailGate jail,
            CombatGate combat,
            RequestIgnores ignores,
            TeleportEngine engine,
            Clock clock) {
        this.ignores = Objects.requireNonNull(ignores, "ignores");
        this.requests = Objects.requireNonNull(requests, "requests");
        this.flags = Objects.requireNonNull(flags, "flags");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.jail = Objects.requireNonNull(jail, "jail");
        this.combat = Objects.requireNonNull(combat, "combat");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Result<TeleportRequest, TeleportError> request(
            PlayerRef requester, PlayerRef target, RequestDirection direction) {
        Result<TeleportRequest, TeleportError> opened = open(requester, target, direction);
        if (opened.isOk()) {
            engine.stampForPhase(requester, CooldownStartPhase.REQUEST);
        }
        return opened;
    }

    public List<Result<TeleportRequest, TeleportError>> requestEach(
            PlayerRef requester, List<PlayerRef> targets, RequestDirection direction) {
        Objects.requireNonNull(targets, "targets");
        List<Result<TeleportRequest, TeleportError>> results = new ArrayList<>(targets.size());
        for (PlayerRef target : targets) {
            results.add(open(requester, target, direction));
        }
        if (results.stream().anyMatch(Result::isOk)) {
            engine.stampForPhase(requester, CooldownStartPhase.REQUEST);
        }
        return results;
    }

    private Result<TeleportRequest, TeleportError> open(
            PlayerRef requester, PlayerRef target, RequestDirection direction) {
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(direction, "direction");
        Optional<TeleportError> rejected = gate(requester, target);
        if (rejected.isPresent()) {
            return Result.err(rejected.get());
        }
        Instant expiresAt = clock.instant().plus(settings.requestTtl());
        Transition opened = TeleportRequest.open(requester, target, direction, expiresAt);
        requests.store(opened.request());
        events.publish(opened.event());
        announce(opened.request(), direction);
        return Result.ok(opened.request());
    }

    private Optional<TeleportError> gate(PlayerRef requester, PlayerRef target) {
        Optional<TeleportError> refused = refuseRequester(requester, target);
        if (refused.isPresent()) {
            return refused;
        }
        Optional<TeleportError> declined = targetRefusal(requester, target);
        if (declined.isPresent()) {
            return reject(requester, declined.get());
        }
        return Optional.empty();
    }

    public Optional<TeleportError> refuseRequester(PlayerRef requester, PlayerRef target) {
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(target, "target");
        if (jail.isJailed(requester)) {
            return reject(requester, TeleportError.JAILED);
        }
        if (jail.isFrozen(requester)) {
            return reject(requester, TeleportError.FROZEN);
        }
        if (combat.isTagged(requester)) {
            return reject(requester, TeleportError.COMBAT_TAGGED);
        }
        if (requester.equals(target)) {
            return reject(requester, TeleportError.SELF_REQUEST);
        }
        return Optional.empty();
    }

    public Optional<TeleportError> targetRefusal(PlayerRef requester, PlayerRef target) {
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(target, "target");
        if (!flags.acceptsRequests(target)) {
            return Optional.of(TeleportError.TARGET_TOGGLED_OFF);
        }
        if (flags.hasBlocked(target, requester) || ignores.ignores(target, requester)) {
            return Optional.of(TeleportError.REQUESTER_BLOCKED);
        }
        return Optional.empty();
    }

    public TeleportRequest receive(
            RequestId id, PlayerRef requester, PlayerRef target, RequestDirection direction, Duration ttl) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(ttl, "ttl");
        Transition opened = TeleportRequest.open(
                id, requester, target, direction, clock.instant().plus(ttl));
        requests.store(opened.request());
        events.publish(opened.event());
        notifier.send(target, receivedKey(direction), Map.of("player", requester.name()));
        return opened.request();
    }

    private Optional<TeleportError> reject(PlayerRef requester, TeleportError error) {
        notifier.send(requester, error.messageKey());
        return Optional.of(error);
    }

    private void announce(TeleportRequest request, RequestDirection direction) {
        Map<String, String> requesterPh = Map.of("player", request.target().name());
        notifier.send(request.requester(), TeleportMessageKey.TPA_SENT, requesterPh);
        notifier.send(
                request.target(),
                receivedKey(direction),
                Map.of("player", request.requester().name()));
    }

    private static TeleportMessageKey receivedKey(RequestDirection direction) {
        return direction == RequestDirection.TO_TARGET
                ? TeleportMessageKey.TPA_RECEIVED
                : TeleportMessageKey.TPA_HERE_RECEIVED;
    }
}
