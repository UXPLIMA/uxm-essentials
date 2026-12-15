package com.uxplima.uxmessentials.worlds.domain;

import java.util.Locale;
import java.util.Optional;

public enum WorldEnvironment {
    NORMAL,
    NETHER,
    THE_END;

    public static Optional<WorldEnvironment> parse(String raw) {
        String wanted = raw.strip().toUpperCase(Locale.ROOT);
        for (WorldEnvironment environment : values()) {
            if (environment.name().equals(wanted)) {
                return Optional.of(environment);
            }
        }
        return Optional.empty();
    }
}
