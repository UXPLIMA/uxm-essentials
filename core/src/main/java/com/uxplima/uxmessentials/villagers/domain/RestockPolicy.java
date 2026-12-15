package com.uxplima.uxmessentials.villagers.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public record RestockPolicy(Duration interval) {

    public RestockPolicy {
        Objects.requireNonNull(interval, "interval");
        if (interval.isZero() || interval.isNegative()) {
            throw new IllegalArgumentException("restock interval must be strictly positive: " + interval);
        }
    }

    public static RestockPolicy ofSeconds(long seconds) {
        return new RestockPolicy(Duration.ofSeconds(seconds));
    }

    public boolean restockDue(Instant lastRestock, Instant now) {
        Objects.requireNonNull(lastRestock, "lastRestock");
        Objects.requireNonNull(now, "now");
        return !now.isBefore(lastRestock.plus(interval));
    }
}
