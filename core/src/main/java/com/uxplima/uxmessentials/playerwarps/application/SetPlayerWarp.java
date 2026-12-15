package com.uxplima.uxmessentials.playerwarps.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpLimit;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import com.uxplima.uxmessentials.playerwarps.domain.ReservedWarpNames;
import com.uxplima.uxmessentials.playerwarps.domain.event.PlayerWarpCreated;
import com.uxplima.uxmessentials.playerwarps.domain.event.PlayerWarpCreating;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.DomainGate;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.shared.domain.WorldBlacklist;

public final class SetPlayerWarp {

    private final PlayerWarpRepository repository;
    private final PlayerWarpQuota quota;
    private final PlayerWarpWorldLimit worldLimit;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final DomainGate gate;
    private final Clock clock;
    private final WorldBlacklist worldBlacklist;
    private final Optional<String> recordedServer;

    public SetPlayerWarp(
            PlayerWarpRepository repository,
            PlayerWarpQuota quota,
            Notifier notifier,
            DomainEventPublisher events,
            Clock clock,
            WorldBlacklist worldBlacklist,
            Optional<String> recordedServer) {
        this(repository, quota, notifier, events, DomainGate.allowAll(), clock, worldBlacklist, recordedServer);
    }

    public SetPlayerWarp(
            PlayerWarpRepository repository,
            PlayerWarpQuota quota,
            Notifier notifier,
            DomainEventPublisher events,
            DomainGate gate,
            Clock clock,
            WorldBlacklist worldBlacklist,
            Optional<String> recordedServer) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.quota = Objects.requireNonNull(quota, "quota");
        this.worldLimit = new PlayerWarpWorldLimit(quota, repository, notifier, worldBlacklist);
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.gate = Objects.requireNonNull(gate, "gate");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.worldBlacklist = Objects.requireNonNull(worldBlacklist, "worldBlacklist");
        this.recordedServer = Objects.requireNonNull(recordedServer, "recordedServer");
    }

    public Result<Unit, PlayerWarpError> set(PlayerRef owner, String ownerName, PlayerWarpName name, Position at) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(ownerName, "ownerName");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(at, "at");

        if (ReservedWarpNames.isReserved(name)) {
            notifier.send(owner, PlayerWarpError.RESERVED_NAME.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.RESERVED_NAME);
        }

        if (worldBlacklist.bars(at.world())) {
            notifier.send(
                    owner,
                    PlayerWarpError.WORLD_BLACKLISTED.messageKey(),
                    Map.of("world", at.world().name()));
            return Result.err(PlayerWarpError.WORLD_BLACKLISTED);
        }

        Optional<PlayerWarp> existing = repository.findByName(name);
        if (existing.isEmpty()) {
            return create(owner, ownerName, name, at);
        }
        return reanchorOrReject(owner, existing.get(), at);
    }

    private Result<Unit, PlayerWarpError> reanchorOrReject(PlayerRef owner, PlayerWarp existing, Position at) {
        if (!existing.owner().uuid().equals(owner.uuid())) {
            notifier.send(
                    owner,
                    PlayerWarpError.NAME_TAKEN.messageKey(),
                    Map.of("warp", existing.name().value()));
            return Result.err(PlayerWarpError.NAME_TAKEN);
        }
        Optional<PlayerWarpError> refused = worldLimit.refusesMove(owner, existing, at.world());
        if (refused.isPresent()) {
            return Result.err(refused.get());
        }
        repository.save(existing.movedTo(at, recordedServer, clock.instant()));
        notifier.send(
                owner,
                PlayerwarpsMessageKey.PWARP_MOVED,
                Map.of("warp", existing.name().value()));
        return Result.ok();
    }

    private Result<Unit, PlayerWarpError> create(PlayerRef owner, String ownerName, PlayerWarpName name, Position at) {
        PlayerWarpLimit limit = quota.resolve(owner);
        if (limit.isReachedAt(repository.count(owner))) {
            notifier.send(
                    owner, PlayerWarpError.LIMIT_REACHED.messageKey(), Map.of("limit", Integer.toString(limit.cap())));
            return Result.err(PlayerWarpError.LIMIT_REACHED);
        }
        if (!worldLimit.admitsNew(owner, owner, at.world())) {
            return Result.err(PlayerWarpError.LIMIT_REACHED);
        }
        if (!gate.allows(new PlayerWarpCreating(owner, name, at))) {
            notifier.send(owner, PlayerWarpError.VETOED.messageKey(), Map.of("warp", name.value()));
            return Result.err(PlayerWarpError.VETOED);
        }
        repository.save(
                PlayerWarp.create(owner, ownerName, name, at, clock.instant()).onServer(recordedServer));
        events.publish(new PlayerWarpCreated(owner, name, at));
        notifier.send(owner, PlayerwarpsMessageKey.PWARP_SET, Map.of("warp", name.value()));
        return Result.ok();
    }
}
