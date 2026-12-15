package com.uxplima.uxmessentials.communication.domain;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

public record AnnouncerSettings(Optional<Duration> interval, OptionalInt minOnlinePlayers) {

    public AnnouncerSettings {
        Objects.requireNonNull(interval, "interval");
        Objects.requireNonNull(minOnlinePlayers, "minOnlinePlayers");
        interval.ifPresent(value -> {
            if (value.isZero() || value.isNegative()) {
                throw new IllegalArgumentException("announcer interval override must be positive: " + value);
            }
        });
        minOnlinePlayers.ifPresent(value -> {
            if (value < 0) {
                throw new IllegalArgumentException("announcer min-players override must not be negative: " + value);
            }
        });
    }

    public static AnnouncerSettings unset() {
        return new AnnouncerSettings(Optional.empty(), OptionalInt.empty());
    }

    public AnnouncerSettings withIntervalSeconds(long seconds) {
        Optional<Duration> next = seconds > 0 ? Optional.of(Duration.ofSeconds(seconds)) : Optional.empty();
        return new AnnouncerSettings(next, minOnlinePlayers);
    }

    public AnnouncerSettings withMinOnlinePlayers(int players) {
        OptionalInt next = players >= 0 ? OptionalInt.of(players) : OptionalInt.empty();
        return new AnnouncerSettings(interval, next);
    }

    public AnnouncerConfig applyTo(AnnouncerConfig config) {
        Objects.requireNonNull(config, "config");
        Duration effectiveInterval = interval.orElse(config.defaultInterval());
        int effectiveGate = minOnlinePlayers.orElse(config.minOnlinePlayers());
        return new AnnouncerConfig(effectiveInterval, effectiveGate, config.ordering(), config.announcements());
    }
}
