package com.uxplima.uxmessentials.itemworld.domain;

import java.util.Locale;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

public record TimeSpec(long ticks, Mode mode) {

    private static final long DAY_TICKS = 24_000L;

    public enum Mode {
        SET,
        ADD
    }

    public TimeSpec {
        if (ticks < 0) {
            throw new IllegalArgumentException("ticks must be non-negative: " + ticks);
        }
        if (mode == Mode.SET && ticks >= DAY_TICKS) {
            throw new IllegalArgumentException("set ticks must be within a day: " + ticks);
        }
    }

    public static TimeSpec day() {
        return new TimeSpec(1_000L, Mode.SET);
    }

    public static TimeSpec night() {
        return new TimeSpec(13_000L, Mode.SET);
    }

    public static Optional<TimeSpec> parse(Mode mode, String rawValue) {
        if (mode == null || rawValue == null || rawValue.isBlank()) {
            return Optional.empty();
        }
        String value = rawValue.trim().toLowerCase(Locale.ROOT);
        Long keyword = keyword(value);
        long ticks;
        if (keyword != null) {
            ticks = keyword;
        } else {
            try {
                ticks = Long.parseLong(value);
            } catch (NumberFormatException notANumber) {
                return Optional.empty();
            }
        }
        if (ticks < 0 || (mode == Mode.SET && ticks >= DAY_TICKS)) {
            return Optional.empty();
        }
        return Optional.of(new TimeSpec(ticks, mode));
    }

    private static @Nullable Long keyword(String value) {
        return switch (value) {
            case "day" -> 1_000L;
            case "noon" -> 6_000L;
            case "sunset" -> 12_000L;
            case "night" -> 13_000L;
            case "midnight" -> 18_000L;
            case "sunrise" -> 23_000L;
            default -> null;
        };
    }
}
