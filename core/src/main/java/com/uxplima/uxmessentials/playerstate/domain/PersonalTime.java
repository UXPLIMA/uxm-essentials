package com.uxplima.uxmessentials.playerstate.domain;

import java.util.Locale;
import java.util.Optional;

public record PersonalTime(long ticks, boolean reset) {

    public static final long TICKS_PER_DAY = 24_000L;

    public PersonalTime {
        if (!reset) {
            ticks = Math.floorMod(ticks, TICKS_PER_DAY);
        }
    }

    public static PersonalTime resetTime() {
        return new PersonalTime(0L, true);
    }

    public static Optional<PersonalTime> parse(String raw) {
        if (raw == null) {
            return Optional.empty();
        }
        String token = raw.strip().toLowerCase(Locale.ROOT);
        return switch (token) {
            case "reset" -> Optional.of(resetTime());
            case "day" -> Optional.of(fixed(1_000L));
            case "noon" -> Optional.of(fixed(6_000L));
            case "sunset" -> Optional.of(fixed(12_000L));
            case "night" -> Optional.of(fixed(14_000L));
            case "midnight" -> Optional.of(fixed(18_000L));
            case "sunrise" -> Optional.of(fixed(23_000L));
            default -> parseTicks(token);
        };
    }

    private static PersonalTime fixed(long ticks) {
        return new PersonalTime(ticks, false);
    }

    private static Optional<PersonalTime> parseTicks(String token) {
        try {
            return Optional.of(fixed(Long.parseLong(token)));
        } catch (NumberFormatException ignored) {
            return Optional.empty();
        }
    }
}
