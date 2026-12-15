package com.uxplima.uxmessentials.playerwarps.domain;

import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public enum WarpAccess {
    PUBLIC,
    PASSWORD,
    WHITELIST,
    PRIVATE;

    public static Optional<WarpAccess> parse(@Nullable String token) {
        if (token == null) {
            return Optional.empty();
        }
        String normalised = token.strip().toUpperCase(Locale.ROOT);
        if (normalised.isEmpty()) {
            return Optional.empty();
        }
        for (WarpAccess access : values()) {
            if (access.name().equals(normalised)) {
                return Optional.of(access);
            }
        }
        return Optional.empty();
    }
}
