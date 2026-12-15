package com.uxplima.uxmessentials.worlds.domain;

import java.util.Objects;
import java.util.Optional;

public record WorldDefaults(
        WorldEnvironment environment, WorldGenType worldType, boolean generateStructures, WorldSettings settings) {

    public WorldDefaults {
        Objects.requireNonNull(environment, "environment");
        Objects.requireNonNull(worldType, "worldType");
        Objects.requireNonNull(settings, "settings");
    }

    public static WorldDefaults vanilla() {
        return new WorldDefaults(WorldEnvironment.NORMAL, WorldGenType.NORMAL, true, WorldSettings.defaults());
    }

    public WorldSpec specFor(WorldCreateOptions options) {
        Objects.requireNonNull(options, "options");
        return new WorldSpec(
                options.environment().orElse(environment),
                options.worldType().orElse(worldType),
                options.seed(),
                options.generator(),
                generateStructures,
                Optional.empty());
    }
}
