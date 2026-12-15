package com.uxplima.uxmessentials.playerwarps.domain;

import java.util.Objects;

public record IconSpec(String value) {

    public static final int MAX_LENGTH = 256;

    public IconSpec {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("icon spec must not be blank");
        }
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "icon spec must be at most " + MAX_LENGTH + " characters: " + value.length());
        }
    }

    public static IconSpec of(String raw) {
        Objects.requireNonNull(raw, "raw");
        return new IconSpec(raw.strip());
    }
}
