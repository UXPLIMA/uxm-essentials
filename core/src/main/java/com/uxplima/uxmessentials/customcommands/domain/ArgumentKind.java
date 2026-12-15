package com.uxplima.uxmessentials.customcommands.domain;

import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public enum ArgumentKind {
    STRING,
    INT,
    DOUBLE,
    BOOL,
    MATERIAL,
    WORLD,
    ONLINE_PLAYER,
    PLAYER;

    public static Optional<ArgumentKind> parse(@Nullable String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String key = raw.strip().toLowerCase(Locale.ROOT).replace('_', '-').replace(' ', '-');
        return switch (key) {
            case "string", "word", "text" -> Optional.of(STRING);
            case "rest", "greedy", "remainder" -> Optional.of(STRING);
            case "int", "integer" -> Optional.of(INT);
            case "double", "decimal", "number" -> Optional.of(DOUBLE);
            case "bool", "boolean" -> Optional.of(BOOL);
            case "material", "item" -> Optional.of(MATERIAL);
            case "world" -> Optional.of(WORLD);
            case "online-player", "player-online" -> Optional.of(ONLINE_PLAYER);
            case "player", "offline-player", "any-player" -> Optional.of(PLAYER);
            default -> Optional.empty();
        };
    }

    public static boolean isRestToken(@Nullable String raw) {
        if (raw == null) {
            return false;
        }
        String key = raw.strip().toLowerCase(Locale.ROOT).replace('_', '-').replace(' ', '-');
        return key.equals("rest") || key.equals("greedy") || key.equals("remainder");
    }

    public boolean numeric() {
        return this == INT || this == DOUBLE;
    }

    public String token() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }
}
