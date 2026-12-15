package com.uxplima.uxmessentials.warps.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.DomainGate;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.shared.domain.WorldBlacklist;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpCost;
import com.uxplima.uxmessentials.warps.domain.WarpError;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;
import com.uxplima.uxmessentials.warps.domain.event.WarpCreated;
import com.uxplima.uxmessentials.warps.domain.event.WarpCreating;
import com.uxplima.uxmessentials.warps.domain.event.WarpMoved;

public final class SetWarp {

    private final WarpRepository repository;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final DomainGate gate;
    private final Clock clock;
    private final WorldBlacklist worldBlacklist;
    private final Optional<String> recordedServer;

    public SetWarp(
            WarpRepository repository,
            Notifier notifier,
            DomainEventPublisher events,
            Clock clock,
            WorldBlacklist worldBlacklist,
            Optional<String> recordedServer) {
        this(repository, notifier, events, DomainGate.allowAll(), clock, worldBlacklist, recordedServer);
    }

    public SetWarp(
            WarpRepository repository,
            Notifier notifier,
            DomainEventPublisher events,
            DomainGate gate,
            Clock clock,
            WorldBlacklist worldBlacklist,
            Optional<String> recordedServer) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.gate = Objects.requireNonNull(gate, "gate");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.worldBlacklist = Objects.requireNonNull(worldBlacklist, "worldBlacklist");
        this.recordedServer = Objects.requireNonNull(recordedServer, "recordedServer");
    }

    public Result<Unit, WarpError> set(PlayerRef owner, WarpName name, Position at) {
        return set(owner, name, at, WarpCost.free(), Optional.empty());
    }

    public Result<Unit, WarpError> set(
            PlayerRef owner, WarpName name, Position at, WarpCost cost, Optional<String> requiredPermission) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(cost, "cost");
        Objects.requireNonNull(requiredPermission, "requiredPermission");

        if (worldBlacklist.bars(at.world())) {
            notifier.send(
                    owner,
                    WarpError.WORLD_BLACKLISTED.messageKey(),
                    Map.of("world", at.world().name()));
            return Result.err(WarpError.WORLD_BLACKLISTED);
        }

        Optional<Warp> existing = repository.find(name);
        return existing.isPresent()
                ? reanchor(owner, existing.get(), at)
                : create(owner, name, at, cost, requiredPermission);
    }

    private Result<Unit, WarpError> create(
            PlayerRef owner, WarpName name, Position at, WarpCost cost, Optional<String> requiredPermission) {
        if (!gate.allows(new WarpCreating(name, owner, at))) {
            notifier.send(owner, WarpError.VETOED.messageKey(), Map.of("warp", name.value()));
            return Result.err(WarpError.VETOED);
        }
        Warp created = Warp.create(name, at, owner, clock.instant(), cost, requiredPermission);
        Warp warp = recordedServer.map(created::onServer).orElse(created);
        repository.save(warp);
        events.publish(new WarpCreated(name, owner, at));
        notifier.send(owner, WarpsMessageKey.WARP_SET, Map.of("warp", name.value()));
        return Result.ok();
    }

    private Result<Unit, WarpError> reanchor(PlayerRef owner, Warp existing, Position at) {
        repository.save(existing.movedTo(at, recordedServer));
        events.publish(new WarpMoved(existing.name(), owner, at));
        notifier.send(
                owner,
                WarpsMessageKey.WARP_MOVED,
                Map.of("warp", existing.name().value()));
        return Result.ok();
    }
}
