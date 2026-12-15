package com.uxplima.uxmessentials.worlds.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.worlds.application.port.WorldEngine;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldCreateOptions;
import com.uxplima.uxmessentials.worlds.domain.WorldDefaults;
import com.uxplima.uxmessentials.worlds.domain.WorldError;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import com.uxplima.uxmessentials.worlds.domain.WorldsMessageKey;
import com.uxplima.uxmessentials.worlds.domain.event.WorldCreated;

public final class CreateWorld {

    private final WorldRepository repository;
    private final WorldEngine engine;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final Scheduler scheduler;
    private final Clock clock;
    private final Supplier<WorldDefaults> defaults;

    public CreateWorld(
            WorldRepository repository,
            WorldEngine engine,
            Notifier notifier,
            DomainEventPublisher events,
            Scheduler scheduler,
            Clock clock,
            Supplier<WorldDefaults> defaults) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.defaults = Objects.requireNonNull(defaults, "defaults");
    }

    public Result<Unit, WorldError> create(
            PlayerRef creator, WorldName name, WorldCreateOptions options, boolean autoLoad) {
        Objects.requireNonNull(creator, "creator");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(options, "options");
        if (repository.exists(name) || engine.exists(name)) {
            notifier.send(creator, WorldError.ALREADY_EXISTS.messageKey(), Map.of("world", name.value()));
            return Result.err(WorldError.ALREADY_EXISTS);
        }
        WorldDefaults current = defaults.get();
        ManagedWorld world = ManagedWorld.created(
                        name, current.specFor(options), autoLoad, Optional.of(creator.uuid()), clock.instant())
                .withSettings(current.settings());
        Result<Unit, WorldError> created = engine.create(world);
        if (created.isErr()) {
            notifier.send(creator, created.errorOrThrow().messageKey(), Map.of("world", name.value()));
            return created;
        }
        ManagedWorld known = engine.uidOf(name).map(world::withKnownUid).orElse(world);
        scheduler.async(() -> persistOffTick(creator, name, known));
        return Result.ok();
    }

    private void persistOffTick(PlayerRef creator, WorldName name, ManagedWorld world) {
        repository.save(world);
        events.publish(new WorldCreated(name));
        scheduler.onEntity(
                creator, () -> notifier.send(creator, WorldsMessageKey.WORLD_CREATED, Map.of("world", name.value())));
    }
}
