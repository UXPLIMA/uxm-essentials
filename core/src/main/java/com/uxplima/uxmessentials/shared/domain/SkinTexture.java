package com.uxplima.uxmessentials.shared.domain;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public record SkinTexture(String value, @Nullable String signature) {

    public SkinTexture {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("skin texture value must not be blank");
        }
    }
}
