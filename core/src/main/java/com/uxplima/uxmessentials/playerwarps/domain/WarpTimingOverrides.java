package com.uxplima.uxmessentials.playerwarps.domain;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

public record WarpTimingOverrides(Optional<Double> warmupSeconds, Optional<Double> cooldownSeconds) {

    public WarpTimingOverrides {
        Objects.requireNonNull(warmupSeconds, "warmupSeconds");
        Objects.requireNonNull(cooldownSeconds, "cooldownSeconds");
        requireNonNegative(warmupSeconds, "warmup");
        requireNonNegative(cooldownSeconds, "cooldown");
    }

    public static WarpTimingOverrides none() {
        return new WarpTimingOverrides(Optional.empty(), Optional.empty());
    }

    public Optional<Duration> warmup() {
        return warmupSeconds.map(WarpTimingOverrides::toDuration);
    }

    public Optional<Duration> cooldown() {
        return cooldownSeconds.map(WarpTimingOverrides::toDuration);
    }

    private static Duration toDuration(double seconds) {
        return Duration.ofMillis((long) (seconds * 1000));
    }

    private static void requireNonNegative(Optional<Double> value, String field) {
        value.ifPresent(seconds -> {
            if (seconds < 0) {
                throw new IllegalArgumentException(field + " override must not be negative: " + seconds);
            }
        });
    }
}
