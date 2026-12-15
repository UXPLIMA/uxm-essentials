package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.worlds.application.AutoUnloadPolicy;
import com.uxplima.uxmessentials.worlds.application.WorldsSettings;
import com.uxplima.uxmessentials.worlds.application.port.WorldEngine;
import com.uxplima.uxmessentials.worlds.domain.WorldError;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import com.uxplima.uxmessentials.worlds.domain.event.WorldUnloaded;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldAutoUnloadSweep {

    private final Scheduler scheduler;
    private final WorldEngine engine;
    private final DomainEventPublisher events;
    private final WorldsSettings settings;
    private final Logger log;
    private final Clock clock;

    private final Map<WorldName, Instant> lastNonEmpty = new ConcurrentHashMap<>();

    public WorldAutoUnloadSweep(
            Scheduler scheduler,
            WorldEngine engine,
            DomainEventPublisher events,
            WorldsSettings settings,
            Logger log,
            Clock clock) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.events = Objects.requireNonNull(events, "events");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.log = Objects.requireNonNull(log, "log");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public AutoCloseable start() {
        if (!settings.autoUnloadEnabled()) {
            return () -> {};
        }
        Duration interval = settings.autoUnloadSweepInterval();
        return scheduler.repeatGlobal(this::tick, interval, interval);
    }

    void tick() {
        Instant now = clock.instant();
        Set<WorldName> loaded = engine.loadedWorldNames();
        Duration threshold = settings.autoUnloadIdle();
        Set<String> excluded = settings.autoUnloadExcluded();
        Optional<WorldName> def = engine.defaultWorldName();
        for (WorldName w : loaded) {
            if (skip(w, excluded, def)) {
                continue;
            }
            int players = engine.playerCount(w);
            if (players > 0) {
                lastNonEmpty.put(w, now);
                continue;
            }
            Instant since = lastNonEmpty.computeIfAbsent(w, k -> now);
            if (AutoUnloadPolicy.shouldUnload(players, Duration.between(since, now), threshold)) {
                unloadIdle(w);
            }
        }
        lastNonEmpty.keySet().retainAll(loaded);
    }

    private boolean skip(WorldName w, Set<String> excluded, Optional<WorldName> def) {
        return excluded.contains(w.value())
                || (settings.protectDefaultWorld() && def.filter(w::equals).isPresent());
    }

    private void unloadIdle(WorldName w) {
        Result<Unit, WorldError> r = engine.unload(w, true);
        if (r.isOk()) {
            lastNonEmpty.remove(w);
            events.publish(new WorldUnloaded(w));
            log.info("auto-unloaded idle world {}", w.value());
        } else {
            log.warn("auto-unload of {} skipped: {}", w.value(), r.errorOrThrow());
        }
    }
}
