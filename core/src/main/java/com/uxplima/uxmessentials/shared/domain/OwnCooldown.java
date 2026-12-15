package com.uxplima.uxmessentials.shared.domain;

import java.time.Duration;
import java.util.Objects;

public record OwnCooldown(String clock, Duration length) {

    public OwnCooldown {
        Objects.requireNonNull(clock, "clock");
        Objects.requireNonNull(length, "length");
        if (clock.isBlank()) {
            throw new IllegalArgumentException("a cooldown clock must be named");
        }
        if (length.isNegative()) {
            throw new IllegalArgumentException("a cooldown must not be negative: " + length);
        }
    }
}
