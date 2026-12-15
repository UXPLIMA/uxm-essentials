package com.uxplima.uxmessentials.api.view;

import java.util.Objects;
import java.util.Optional;

public record UxmWorld(
        String name,
        Optional<String> alias,
        String environment,
        String generation,
        Optional<Long> seed,
        boolean autoLoad,
        boolean loaded,
        int playerCount) {

    public UxmWorld {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(alias, "alias");
        Objects.requireNonNull(environment, "environment");
        Objects.requireNonNull(generation, "generation");
        Objects.requireNonNull(seed, "seed");
        if (playerCount < 0) {
            throw new IllegalArgumentException("playerCount must not be negative: " + playerCount);
        }
    }

    public String displayName() {
        return alias.orElse(name);
    }
}
