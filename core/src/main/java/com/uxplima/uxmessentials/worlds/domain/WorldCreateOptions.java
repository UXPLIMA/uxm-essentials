package com.uxplima.uxmessentials.worlds.domain;

import java.util.Objects;
import java.util.Optional;

public record WorldCreateOptions(
        Optional<WorldEnvironment> environment,
        Optional<WorldGenType> worldType,
        Optional<Long> seed,
        Optional<GeneratorRef> generator) {

    public WorldCreateOptions {
        Objects.requireNonNull(environment, "environment");
        Objects.requireNonNull(worldType, "worldType");
        Objects.requireNonNull(seed, "seed");
        Objects.requireNonNull(generator, "generator");
    }

    public static WorldCreateOptions none() {
        return new WorldCreateOptions(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());
    }
}
