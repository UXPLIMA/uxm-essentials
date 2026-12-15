package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.worlds.application.port.WorldEngine;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RepositoryWorldsPlaceholders implements WorldsPlaceholders {

    private final WorldRepository repository;
    private final WorldEngine engine;

    public RepositoryWorldsPlaceholders(WorldRepository repository, WorldEngine engine) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.engine = Objects.requireNonNull(engine, "engine");
    }

    @Override
    public int managedCount() {
        return repository.all().size();
    }

    @Override
    public int loadedCount() {
        return engine.loadedWorldNames().size();
    }

    @Override
    public Optional<String> defaultWorld() {
        return engine.defaultWorldName().map(WorldName::value);
    }

    @Override
    public int defaultWorldPlayers() {
        return engine.defaultWorldName().map(engine::playerCount).orElse(0);
    }
}
