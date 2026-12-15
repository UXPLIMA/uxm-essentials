package com.uxplima.uxmessentials.commandcontrol.domain;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public final class WorldHidePolicies {

    private final HidePolicy base;
    private final Map<String, HidePolicy> byWorld;

    private WorldHidePolicies(HidePolicy base, Map<String, HidePolicy> byWorld) {
        this.base = base;
        this.byWorld = byWorld;
    }

    public static WorldHidePolicies of(HidePolicy base, Map<String, HidePolicy> byWorld) {
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(byWorld, "byWorld");
        Map<String, HidePolicy> normalised = new LinkedHashMap<>();
        byWorld.forEach((world, policy) -> {
            Objects.requireNonNull(world, "world name");
            Objects.requireNonNull(policy, "policy");
            normalised.put(world.trim().toLowerCase(Locale.ROOT), policy);
        });
        return new WorldHidePolicies(base, Map.copyOf(normalised));
    }

    public static WorldHidePolicies ofBase(HidePolicy base) {
        return of(base, Map.of());
    }

    public HidePolicy forWorld(@Nullable String worldName) {
        if (worldName == null || worldName.isBlank()) {
            return base;
        }
        return byWorld.getOrDefault(worldName.trim().toLowerCase(Locale.ROOT), base);
    }

    public boolean hasWorldOverrides() {
        return !byWorld.isEmpty();
    }
}
