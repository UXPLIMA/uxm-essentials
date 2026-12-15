package com.uxplima.uxmessentials.presence.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public enum ActivityKind {
    MOVE("move"),

    ROTATE("rotate"),

    CHAT("chat"),

    COMMAND("command"),

    INTERACT("interact"),

    FISH("fish");

    private final String token;

    ActivityKind(String token) {
        this.token = token;
    }

    public String token() {
        return token;
    }

    public static Optional<ActivityKind> fromToken(String token) {
        Objects.requireNonNull(token, "token");
        String normalized = token.trim().toLowerCase(Locale.ROOT);
        for (ActivityKind kind : values()) {
            if (kind.token.equals(normalized)) {
                return Optional.of(kind);
            }
        }
        return Optional.empty();
    }
}
