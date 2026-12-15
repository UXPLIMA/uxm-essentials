package com.uxplima.uxmessentials.worlds.domain;

import java.util.Locale;
import java.util.Optional;

public enum WorldGenType {
    NORMAL,
    FLAT,
    AMPLIFIED,
    LARGE_BIOMES;

    public static Optional<WorldGenType> parse(String raw) {
        String wanted = raw.strip().toUpperCase(Locale.ROOT);
        for (WorldGenType type : values()) {
            if (type.name().equals(wanted)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
