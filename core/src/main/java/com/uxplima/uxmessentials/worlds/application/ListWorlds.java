package com.uxplima.uxmessentials.worlds.application;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import com.uxplima.uxmessentials.worlds.application.port.WorldEngine;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.domain.NetworkWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldEnvironment;
import com.uxplima.uxmessentials.worlds.domain.WorldName;

public final class ListWorlds {

    private final WorldRepository repository;
    private final WorldEngine engine;
    private final String localScope;
    private final boolean showRemote;

    public ListWorlds(WorldRepository repository, WorldEngine engine, String localScope, boolean showRemote) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.engine = Objects.requireNonNull(engine, "engine");
        this.localScope = Objects.requireNonNull(localScope, "localScope");
        this.showRemote = showRemote;
    }

    public List<WorldListEntry> all() {
        List<NetworkWorld> network = repository.network();
        Set<WorldName> held = network.stream()
                .filter(world -> !world.unclaimed())
                .map(NetworkWorld::name)
                .collect(Collectors.toSet());
        return network.stream()
                .filter(world -> world.livesOn(localScope) || !world.unclaimed() || !held.contains(world.name()))
                .map(this::entryOf)
                .flatMap(Optional::stream)
                .sorted(Comparator.comparingInt(WorldListEntry::rank)
                        .thenComparing(entry -> entry.server().orElse(""))
                        .thenComparing(entry -> entry.name().value()))
                .toList();
    }

    private Optional<WorldListEntry> entryOf(NetworkWorld world) {
        WorldEnvironment environment = world.world().spec().environment();
        if (world.livesOn(localScope)) {
            return Optional.of(new WorldListEntry(
                    world.name(), engine.isLoaded(world.name()), environment, Optional.of(localScope), true));
        }
        if (world.unclaimed() || showRemote) {
            return Optional.of(new WorldListEntry(world.name(), false, environment, world.knownServer(), false));
        }
        return Optional.empty();
    }

    public record WorldListEntry(
            WorldName name, boolean loaded, WorldEnvironment environment, Optional<String> server, boolean here) {

        public WorldListEntry {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(environment, "environment");
            Objects.requireNonNull(server, "server");
        }

        public boolean unclaimed() {
            return server.isEmpty();
        }

        private int rank() {
            if (here) {
                return 0;
            }
            return unclaimed() ? 2 : 1;
        }
    }
}
