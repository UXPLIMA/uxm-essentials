package com.uxplima.uxmessentials.kits.domain;

import java.util.Locale;
import java.util.Optional;

public enum KitActionType {
    MESSAGE("message"),

    BROADCAST("broadcast"),

    ACTIONBAR("actionbar"),

    TITLE("title"),

    SOUND("sound"),

    PARTICLE("particle"),

    FIREWORK("firework"),

    CONSOLE_COMMAND("console-command"),

    PLAYER_COMMAND("player-command"),

    CLEAR_INVENTORY("clear-inventory"),

    WAIT_TICKS("wait-ticks");

    private final String token;

    KitActionType(String token) {
        this.token = token;
    }

    public String token() {
        return token;
    }

    public static Optional<KitActionType> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String normalized = raw.strip().toLowerCase(Locale.ROOT).replace('_', '-');
        for (KitActionType type : values()) {
            if (type.token.equals(normalized)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }
}
