package com.uxplima.uxmessentials.playerwarps.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.WarpCapability;
import com.uxplima.uxmessentials.playerwarps.domain.WarpStatus;
import com.uxplima.uxmessentials.playerwarps.domain.event.PlayerWarpDeleted;
import com.uxplima.uxmessentials.playerwarps.domain.event.PlayerWarpDeleting;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.DomainGate;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class ArchivePlayerWarp {

    private final PlayerWarpRepository repository;
    private final WarpAuthorization authorization;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final DomainGate gate;
    private final Clock clock;

    public ArchivePlayerWarp(
            PlayerWarpRepository repository,
            WarpAuthorization authorization,
            Notifier notifier,
            DomainEventPublisher events,
            Clock clock) {
        this(repository, authorization, notifier, events, DomainGate.allowAll(), clock);
    }

    public ArchivePlayerWarp(
            PlayerWarpRepository repository,
            WarpAuthorization authorization,
            Notifier notifier,
            DomainEventPublisher events,
            DomainGate gate,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.authorization = Objects.requireNonNull(authorization, "authorization");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.gate = Objects.requireNonNull(gate, "gate");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Result<Unit, PlayerWarpError> archive(PlayerRef actor, PlayerWarpName name) {
        return gated(actor, name, warp -> {
            repository.save(warp.withStatus(WarpStatus.ARCHIVED, clock.instant()));
            notifier.send(actor, PlayerwarpsMessageKey.PWARP_ARCHIVED, Map.of("warp", name.value()));
            return Result.ok();
        });
    }

    public Result<Unit, PlayerWarpError> restore(PlayerRef actor, PlayerWarpName name) {
        return gated(actor, name, warp -> {
            repository.save(warp.withStatus(WarpStatus.ACTIVE, clock.instant()));
            notifier.send(actor, PlayerwarpsMessageKey.PWARP_RESTORED, Map.of("warp", name.value()));
            return Result.ok();
        });
    }

    public Result<Unit, PlayerWarpError> hardDelete(PlayerRef actor, PlayerWarpName name) {
        return gated(actor, name, warp -> {
            if (!gate.allows(new PlayerWarpDeleting(warp.owner(), name))) {
                notifier.send(actor, PlayerWarpError.VETOED.messageKey(), Map.of("warp", name.value()));
                return Result.err(PlayerWarpError.VETOED);
            }
            repository.deleteById(warp.id().orElseThrow());
            events.publish(new PlayerWarpDeleted(warp.owner(), name));
            notifier.send(actor, PlayerwarpsMessageKey.PWARP_DELETED, Map.of("warp", name.value()));
            return Result.ok();
        });
    }

    public Result<Unit, PlayerWarpError> adminRestore(PlayerWarpId id) {
        Objects.requireNonNull(id, "id");
        Optional<PlayerWarp> found = repository.findById(id);
        if (found.isEmpty()) {
            return Result.err(PlayerWarpError.NOT_FOUND);
        }
        repository.save(found.get().withStatus(WarpStatus.ACTIVE, clock.instant()));
        return Result.ok();
    }

    public Result<Unit, PlayerWarpError> adminHardDelete(PlayerWarpId id) {
        Objects.requireNonNull(id, "id");
        Optional<PlayerWarp> found = repository.findById(id);
        if (found.isEmpty()) {
            return Result.err(PlayerWarpError.NOT_FOUND);
        }
        PlayerWarp warp = found.get();
        repository.deleteById(warp.id().orElseThrow());
        events.publish(new PlayerWarpDeleted(warp.owner(), warp.name()));
        return Result.ok();
    }

    private Result<Unit, PlayerWarpError> gated(
            PlayerRef actor,
            PlayerWarpName name,
            java.util.function.Function<PlayerWarp, Result<Unit, PlayerWarpError>> body) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Optional<PlayerWarp> found = repository.findByName(name);
        if (found.isEmpty()) {
            notifier.send(actor, PlayerWarpError.NOT_FOUND.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.NOT_FOUND);
        }
        PlayerWarp warp = found.get();
        if (!authorization.allows(warp, actor.uuid(), WarpCapability.DELETE)) {
            notifier.send(actor, PlayerWarpError.NO_PERMISSION.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.NO_PERMISSION);
        }
        return body.apply(warp);
    }
}
