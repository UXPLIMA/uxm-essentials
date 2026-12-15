package com.uxplima.uxmessentials.warps.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.shared.domain.WorldBlacklist;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpError;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import com.uxplima.uxmessentials.warps.domain.WarpsMessageKey;
import com.uxplima.uxmessentials.warps.domain.event.WarpMoved;

public final class MoveWarp {

    private final WarpRepository repository;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final WorldBlacklist worldBlacklist;
    private final Optional<String> recordedServer;

    public MoveWarp(
            WarpRepository repository,
            Notifier notifier,
            DomainEventPublisher events,
            WorldBlacklist worldBlacklist,
            Optional<String> recordedServer) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.worldBlacklist = Objects.requireNonNull(worldBlacklist, "worldBlacklist");
        this.recordedServer = Objects.requireNonNull(recordedServer, "recordedServer");
    }

    public Result<Unit, WarpError> move(PlayerRef actor, WarpName name, Position at) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(at, "at");
        Optional<Warp> existing = repository.find(name);
        if (existing.isEmpty()) {
            notifier.send(actor, WarpError.NOT_FOUND.messageKey(), Map.of("warp", name.value()));
            return Result.err(WarpError.NOT_FOUND);
        }
        if (worldBlacklist.bars(at.world())) {
            notifier.send(
                    actor,
                    WarpError.WORLD_BLACKLISTED.messageKey(),
                    Map.of("world", at.world().name()));
            return Result.err(WarpError.WORLD_BLACKLISTED);
        }
        repository.save(existing.get().movedTo(at, recordedServer));
        events.publish(new WarpMoved(name, actor, at));
        notifier.send(actor, WarpsMessageKey.WARP_MOVED, Map.of("warp", name.value()));
        return Result.ok();
    }
}
