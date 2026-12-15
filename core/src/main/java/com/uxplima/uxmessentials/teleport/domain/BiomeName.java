package com.uxplima.uxmessentials.teleport.domain;

import java.util.Locale;
import java.util.Objects;

public record BiomeName(String value) {

    public BiomeName {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("biome name must not be blank");
        }
    }

    public static BiomeName of(String raw) {
        return new BiomeName(Objects.requireNonNull(raw, "raw").trim().toLowerCase(Locale.ROOT));
    }
}
