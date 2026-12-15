package com.uxplima.uxmessentials.playerstate.domain;

import java.util.Locale;
import java.util.Optional;

public enum PersonalWeather {
    CLEAR,
    RAIN,
    RESET;

    public static Optional<PersonalWeather> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        return switch (raw.strip().toLowerCase(Locale.ROOT)) {
            case "clear", "sun", "sunny" -> Optional.of(CLEAR);
            case "rain", "storm", "downfall", "thunder" -> Optional.of(RAIN);
            case "reset", "off" -> Optional.of(RESET);
            default -> Optional.empty();
        };
    }
}
