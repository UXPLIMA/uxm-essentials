package com.uxplima.uxmessentials.commandcontrol.domain;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public final class WorldRuleSets {

    private final RuleSet base;
    private final Map<String, RuleSet> byWorld;

    private WorldRuleSets(RuleSet base, Map<String, RuleSet> byWorld) {
        this.base = base;
        this.byWorld = byWorld;
    }

    public static WorldRuleSets of(RuleSet base, Map<String, RuleSet> byWorld) {
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(byWorld, "byWorld");
        Map<String, RuleSet> normalised = new LinkedHashMap<>();
        byWorld.forEach((world, rules) -> {
            Objects.requireNonNull(world, "world name");
            Objects.requireNonNull(rules, "rules");
            normalised.put(world.trim().toLowerCase(Locale.ROOT), rules);
        });
        return new WorldRuleSets(base, Map.copyOf(normalised));
    }

    public static WorldRuleSets ofBase(RuleSet base) {
        return of(base, Map.of());
    }

    public RuleSet forWorld(@Nullable String worldName) {
        if (worldName == null || worldName.isBlank()) {
            return base;
        }
        return byWorld.getOrDefault(worldName.trim().toLowerCase(Locale.ROOT), base);
    }

    public boolean hasOverrideFor(@Nullable String worldName) {
        if (worldName == null || worldName.isBlank()) {
            return false;
        }
        return byWorld.containsKey(worldName.trim().toLowerCase(Locale.ROOT));
    }

    public boolean hasWorldOverrides() {
        return !byWorld.isEmpty();
    }
}
