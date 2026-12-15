package com.uxplima.uxmessentials.homes.domain;

import java.util.Objects;

public record HomeLabel(String value) {

    public static final int MAX_LENGTH = 32;

    public HomeLabel {
        Objects.requireNonNull(value, "value");
    }

    public static HomeLabel of(String raw) {
        Objects.requireNonNull(raw, "raw");
        String trimmed = raw.strip();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("home label must not be blank");
        }
        if (trimmed.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("home label must be at most " + MAX_LENGTH + " characters");
        }
        return new HomeLabel(trimmed);
    }

    @Override
    public String toString() {
        return value;
    }
}
