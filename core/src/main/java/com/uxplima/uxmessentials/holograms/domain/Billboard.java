package com.uxplima.uxmessentials.holograms.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public enum Billboard {
    CENTER,

    FIXED,

    VERTICAL,

    HORIZONTAL;

    public static Optional<Billboard> parse(String raw) {
        Objects.requireNonNull(raw, "raw");
        String normalised = raw.strip().toUpperCase(Locale.ROOT);
        for (Billboard value : values()) {
            if (value.name().equals(normalised)) {
                return Optional.of(value);
            }
        }
        return Optional.empty();
    }
}
