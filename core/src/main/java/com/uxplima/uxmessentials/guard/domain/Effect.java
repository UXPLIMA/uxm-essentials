package com.uxplima.uxmessentials.guard.domain;

import java.util.Locale;
import java.util.Optional;

public enum Effect {
    ALLOW,
    DENY;

    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<Effect> parse(String raw) {
        return switch (raw.strip().toLowerCase(Locale.ROOT)) {
            case "allow", "izin" -> Optional.of(ALLOW);
            case "deny", "yasak" -> Optional.of(DENY);
            default -> Optional.empty();
        };
    }
}
