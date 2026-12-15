package com.uxplima.uxmessentials.api.view;

import java.time.Duration;
import java.util.Objects;

public record UxmPlaytime(
        Duration todayActive,
        Duration todayAfk,
        Duration weekActive,
        Duration weekAfk,
        Duration monthActive,
        Duration monthAfk,
        Duration totalActive,
        Duration totalAfk) {

    public UxmPlaytime {
        Objects.requireNonNull(todayActive, "todayActive");
        Objects.requireNonNull(todayAfk, "todayAfk");
        Objects.requireNonNull(weekActive, "weekActive");
        Objects.requireNonNull(weekAfk, "weekAfk");
        Objects.requireNonNull(monthActive, "monthActive");
        Objects.requireNonNull(monthAfk, "monthAfk");
        Objects.requireNonNull(totalActive, "totalActive");
        Objects.requireNonNull(totalAfk, "totalAfk");
    }

    public static UxmPlaytime empty() {
        Duration zero = Duration.ZERO;
        return new UxmPlaytime(zero, zero, zero, zero, zero, zero, zero, zero);
    }

    public Duration totalConnected() {
        return totalActive.plus(totalAfk);
    }
}
