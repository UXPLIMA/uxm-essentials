package com.uxplima.uxmessentials.playerwarps.domain;

import java.util.Objects;

public record WarpDescription(String value) {

    public static final int MAX_LENGTH = 512;

    public WarpDescription {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("warp description must not be blank");
        }
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "warp description must be at most " + MAX_LENGTH + " characters: " + value.length());
        }
    }

    public static WarpDescription of(String raw) {
        Objects.requireNonNull(raw, "raw");
        return new WarpDescription(raw.strip());
    }
}
