package com.uxplima.uxmessentials.security.domain;

import java.util.Locale;

public enum SpectatorPolicy {
    ADVENTURE,

    SURVIVAL,

    NONE;

    public static SpectatorPolicy parse(String raw) {
        return switch (raw.strip().toLowerCase(Locale.ROOT)) {
            case "survival" -> SURVIVAL;
            case "none", "off", "keep", "spectator" -> NONE;
            default -> ADVENTURE;
        };
    }
}
