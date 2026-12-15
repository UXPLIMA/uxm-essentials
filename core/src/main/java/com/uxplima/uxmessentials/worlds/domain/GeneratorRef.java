package com.uxplima.uxmessentials.worlds.domain;

import java.util.Objects;

public record GeneratorRef(String value) {

    public GeneratorRef {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("generator ref must not be blank");
        }
    }

    public static GeneratorRef of(String value) {
        return new GeneratorRef(value);
    }
}
