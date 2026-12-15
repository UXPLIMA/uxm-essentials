package com.uxplima.uxmessentials.playerstate.domain;

import java.util.Locale;
import java.util.Optional;

public enum GlowColor {
    DEFAULT,
    BLACK,
    DARK_BLUE,
    DARK_GREEN,
    DARK_AQUA,
    DARK_RED,
    DARK_PURPLE,
    GOLD,
    GRAY,
    DARK_GRAY,
    BLUE,
    GREEN,
    AQUA,
    RED,
    LIGHT_PURPLE,
    YELLOW,
    WHITE;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<GlowColor> fromId(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        String wanted = id.strip().toLowerCase(Locale.ROOT);
        for (GlowColor colour : values()) {
            if (colour.id().equals(wanted)) {
                return Optional.of(colour);
            }
        }
        return Optional.empty();
    }
}
