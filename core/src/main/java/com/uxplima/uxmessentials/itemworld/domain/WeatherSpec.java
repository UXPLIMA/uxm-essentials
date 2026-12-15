package com.uxplima.uxmessentials.itemworld.domain;

import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public record WeatherSpec(Kind kind, Optional<Integer> durationSeconds) {

    public enum Kind {
        CLEAR,
        RAIN,
        THUNDER
    }

    public WeatherSpec {
        java.util.Objects.requireNonNull(kind, "kind");
        java.util.Objects.requireNonNull(durationSeconds, "durationSeconds");
        if (durationSeconds.isPresent() && durationSeconds.get() < 0) {
            throw new IllegalArgumentException("weather duration must be non-negative");
        }
    }

    public static WeatherSpec of(Kind kind) {
        return new WeatherSpec(kind, Optional.empty());
    }

    public static Optional<WeatherSpec> parse(String rawKind, Optional<Integer> durationSeconds) {
        if (rawKind == null || durationSeconds == null) {
            return Optional.empty();
        }
        if (durationSeconds.isPresent() && durationSeconds.get() < 0) {
            return Optional.empty();
        }
        Kind kind = kind(rawKind.trim().toLowerCase(Locale.ROOT));
        return kind == null ? Optional.empty() : Optional.of(new WeatherSpec(kind, durationSeconds));
    }

    private static @Nullable Kind kind(String value) {
        return switch (value) {
            case "clear", "sun", "sunny" -> Kind.CLEAR;
            case "rain", "rainy", "snow" -> Kind.RAIN;
            case "thunder", "storm", "thunderstorm" -> Kind.THUNDER;
            default -> null;
        };
    }
}
