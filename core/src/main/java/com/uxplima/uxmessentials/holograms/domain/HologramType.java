package com.uxplima.uxmessentials.holograms.domain;

import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public enum HologramType {
    TEXT,

    ITEM,

    BLOCK,

    HEAD,

    ENTITY;

    public boolean requiresLines() {
        return this == TEXT;
    }

    public static Optional<HologramType> parse(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(HologramType.valueOf(raw.strip().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Optional.empty();
        }
    }
}
