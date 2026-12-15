package com.uxplima.uxmessentials.commandcontrol.domain;

import java.util.Locale;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public enum SpamAction {
    KICK,
    BLOCK,
    WARN;

    public static SpamAction fromConfig(@Nullable String raw, SpamAction fallback) {
        Objects.requireNonNull(fallback, "fallback");
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "kick" -> KICK;
            case "block" -> BLOCK;
            case "warn" -> WARN;
            default -> fallback;
        };
    }
}
