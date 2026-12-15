package com.uxplima.uxmessentials.playerstate.application;

import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public final class NoFlyWorldPolicy {

    private final Set<String> noFlyWorlds;

    public NoFlyWorldPolicy(Collection<String> noFlyWorlds) {
        Objects.requireNonNull(noFlyWorlds, "noFlyWorlds");
        Set<String> worlds = new HashSet<>();
        for (String world : noFlyWorlds) {
            if (world == null) {
                continue;
            }
            String normalized = world.trim().toLowerCase(Locale.ROOT);
            if (!normalized.isEmpty()) {
                worlds.add(normalized);
            }
        }
        this.noFlyWorlds = Set.copyOf(worlds);
    }

    public boolean isNoFly(String world) {
        Objects.requireNonNull(world, "world");
        return noFlyWorlds.contains(world.toLowerCase(Locale.ROOT));
    }

    public boolean isEmpty() {
        return noFlyWorlds.isEmpty();
    }
}
