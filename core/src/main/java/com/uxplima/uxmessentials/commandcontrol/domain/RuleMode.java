package com.uxplima.uxmessentials.commandcontrol.domain;

import java.util.Locale;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

public enum RuleMode {
    WHITELIST,
    BLACKLIST;

    public static RuleMode fromConfig(@Nullable String raw, RuleMode fallback) {
        Objects.requireNonNull(fallback, "fallback");
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "whitelist" -> WHITELIST;
            case "blacklist" -> BLACKLIST;
            default -> fallback;
        };
    }
}
