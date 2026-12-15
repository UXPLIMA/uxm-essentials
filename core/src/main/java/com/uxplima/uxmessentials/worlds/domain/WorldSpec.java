package com.uxplima.uxmessentials.worlds.domain;

import java.util.Objects;
import java.util.Optional;

public record WorldSpec(
        WorldEnvironment environment,
        WorldGenType worldType,
        Optional<Long> seed,
        Optional<GeneratorRef> generator,
        boolean generateStructures,
        Optional<DimensionKey> dimension) {

    public WorldSpec {
        Objects.requireNonNull(environment, "environment");
        Objects.requireNonNull(worldType, "worldType");
        Objects.requireNonNull(seed, "seed");
        Objects.requireNonNull(generator, "generator");
        Objects.requireNonNull(dimension, "dimension");
    }

    public static WorldSpec normal() {
        return new WorldSpec(
                WorldEnvironment.NORMAL,
                WorldGenType.NORMAL,
                Optional.empty(),
                Optional.empty(),
                true,
                Optional.empty());
    }
}
