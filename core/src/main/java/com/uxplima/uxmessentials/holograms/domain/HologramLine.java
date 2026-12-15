package com.uxplima.uxmessentials.holograms.domain;

import java.util.Objects;

public record HologramLine(String value) {

    public static final int MAX_LENGTH = 512;

    public HologramLine {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("hologram line must not be blank");
        }
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("hologram line must be at most " + MAX_LENGTH + " characters");
        }
    }

    public static HologramLine of(String raw) {
        Objects.requireNonNull(raw, "raw");
        return new HologramLine(raw.strip());
    }

    @Override
    public String toString() {
        return value;
    }
}
