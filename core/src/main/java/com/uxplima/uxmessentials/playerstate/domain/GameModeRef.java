package com.uxplima.uxmessentials.playerstate.domain;

import java.util.Locale;
import java.util.Optional;

public enum GameModeRef {
    SURVIVAL(0, "survival", "s"),
    CREATIVE(1, "creative", "c"),
    ADVENTURE(2, "adventure", "a"),
    SPECTATOR(3, "spectator", "sp");

    private final int id;
    private final String canonical;
    private final String shortAlias;

    GameModeRef(int id, String canonical, String shortAlias) {
        this.id = id;
        this.canonical = canonical;
        this.shortAlias = shortAlias;
    }

    public int id() {
        return id;
    }

    public String canonical() {
        return canonical;
    }

    public String shortAlias() {
        return shortAlias;
    }

    public boolean flies() {
        return this == CREATIVE || this == SPECTATOR;
    }

    public static Optional<GameModeRef> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String token = raw.strip().toLowerCase(Locale.ROOT);
        for (GameModeRef mode : values()) {
            if (mode.canonical.equals(token)
                    || mode.shortAlias.equals(token)
                    || Integer.toString(mode.id).equals(token)) {
                return Optional.of(mode);
            }
        }
        return Optional.empty();
    }
}
