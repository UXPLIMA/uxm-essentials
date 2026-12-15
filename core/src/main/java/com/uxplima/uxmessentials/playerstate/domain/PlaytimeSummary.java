package com.uxplima.uxmessentials.playerstate.domain;

import java.time.Duration;

public record PlaytimeSummary(
        Duration todayActive,
        Duration todayAfk,
        Duration weekActive,
        Duration weekAfk,
        Duration monthActive,
        Duration monthAfk,
        Duration totalActive,
        Duration totalAfk) {

    public PlaytimeSummary {
        requireNonNegative(todayActive, "todayActive");
        requireNonNegative(todayAfk, "todayAfk");
        requireNonNegative(weekActive, "weekActive");
        requireNonNegative(weekAfk, "weekAfk");
        requireNonNegative(monthActive, "monthActive");
        requireNonNegative(monthAfk, "monthAfk");
        requireNonNegative(totalActive, "totalActive");
        requireNonNegative(totalAfk, "totalAfk");
    }

    public static PlaytimeSummary empty() {
        Duration zero = Duration.ZERO;
        return new PlaytimeSummary(zero, zero, zero, zero, zero, zero, zero, zero);
    }

    public static PlaytimeSummary ofSeconds(
            long todayActive,
            long todayAfk,
            long weekActive,
            long weekAfk,
            long monthActive,
            long monthAfk,
            long totalActive,
            long totalAfk) {
        return new PlaytimeSummary(
                Duration.ofSeconds(todayActive),
                Duration.ofSeconds(todayAfk),
                Duration.ofSeconds(weekActive),
                Duration.ofSeconds(weekAfk),
                Duration.ofSeconds(monthActive),
                Duration.ofSeconds(monthAfk),
                Duration.ofSeconds(totalActive),
                Duration.ofSeconds(totalAfk));
    }

    public Duration totalCombined() {
        return totalActive.plus(totalAfk);
    }

    public PlaytimeSummary withAdjustment(long seconds) {
        if (seconds == 0) {
            return this;
        }
        long active = totalActive.toSeconds() + seconds;
        long afk = totalAfk.toSeconds();
        if (active < 0) {
            afk = Math.max(0, afk + active);
            active = 0;
        }
        return new PlaytimeSummary(
                todayActive,
                todayAfk,
                weekActive,
                weekAfk,
                monthActive,
                monthAfk,
                Duration.ofSeconds(active),
                Duration.ofSeconds(afk));
    }

    private static void requireNonNegative(Duration value, String field) {
        if (value == null) {
            throw new NullPointerException(field);
        }
        if (value.isNegative()) {
            throw new IllegalArgumentException(field + " must not be negative: " + value);
        }
    }
}
