package com.uxplima.uxmessentials.playerwarps.domain;

import java.util.Objects;

public record DisplayName(String value) {

    public static final int MAX_LENGTH = 128;

    public DisplayName {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("display name must not be blank");
        }
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "display name must be at most " + MAX_LENGTH + " characters: " + value.length());
        }
    }

    public static DisplayName of(String raw) {
        Objects.requireNonNull(raw, "raw");
        return new DisplayName(raw.strip());
    }

    @Override
    public String toString() {
        return value;
    }
}
