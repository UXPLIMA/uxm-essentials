package com.uxplima.uxmessentials.shared.domain;

import java.util.Collection;
import java.util.Objects;
import java.util.Set;

public record WorldBlacklist(Set<String> names) {

    private static final WorldBlacklist NONE = new WorldBlacklist(Set.of());

    public WorldBlacklist {
        names = Set.copyOf(Objects.requireNonNull(names, "names"));
    }

    public static WorldBlacklist of(Collection<String> names) {
        return new WorldBlacklist(Set.copyOf(Objects.requireNonNull(names, "names")));
    }

    public static WorldBlacklist none() {
        return NONE;
    }

    public boolean bars(WorldRef world) {
        Objects.requireNonNull(world, "world");
        return names.contains(world.name());
    }
}
