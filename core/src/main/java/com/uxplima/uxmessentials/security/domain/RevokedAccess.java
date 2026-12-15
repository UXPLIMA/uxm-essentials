package com.uxplima.uxmessentials.security.domain;

import java.util.Locale;
import java.util.Objects;

public enum RevokedAccess {
    NOTHING,

    REVERIFY,

    KICK;

    public static RevokedAccess parse(String raw) {
        Objects.requireNonNull(raw, "raw");
        return switch (raw.strip().toLowerCase(Locale.ROOT)) {
            case "nothing", "none" -> NOTHING;
            case "kick" -> KICK;
            default -> REVERIFY;
        };
    }
}
