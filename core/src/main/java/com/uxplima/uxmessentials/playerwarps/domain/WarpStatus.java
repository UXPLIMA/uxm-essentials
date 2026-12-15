package com.uxplima.uxmessentials.playerwarps.domain;

import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public enum WarpStatus {
    ACTIVE,
    SUSPENDED,
    ARCHIVED;

    public static Optional<WarpStatus> parse(@Nullable String token) {
        if (token == null) {
            return Optional.empty();
        }
        String normalised = token.strip().toUpperCase(Locale.ROOT);
        if (normalised.isEmpty()) {
            return Optional.empty();
        }
        for (WarpStatus status : values()) {
            if (status.name().equals(normalised)) {
                return Optional.of(status);
            }
        }
        return Optional.empty();
    }
}
