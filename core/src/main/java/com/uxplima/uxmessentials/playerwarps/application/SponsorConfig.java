package com.uxplima.uxmessentials.playerwarps.application;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;

public record SponsorConfig(
        boolean enabled,
        int slots,
        int durationDays,
        BigDecimal price,
        String currencyId,
        int maxConcurrentPerPlayer,
        Duration cooldown) {

    public SponsorConfig {
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(currencyId, "currencyId");
        Objects.requireNonNull(cooldown, "cooldown");
        if (slots < 0) {
            throw new IllegalArgumentException("sponsor slots must not be negative: " + slots);
        }
        if (durationDays < 1) {
            throw new IllegalArgumentException("sponsor duration-days must be at least 1: " + durationDays);
        }
        if (price.signum() < 0) {
            throw new IllegalArgumentException("sponsor price must not be negative: " + price);
        }
        if (maxConcurrentPerPlayer < 1) {
            throw new IllegalArgumentException(
                    "sponsor max-concurrent-per-player must be at least 1: " + maxConcurrentPerPlayer);
        }
        if (cooldown.isNegative()) {
            throw new IllegalArgumentException("sponsor cooldown must not be negative: " + cooldown);
        }
    }

    public static SponsorConfig disabled() {
        return new SponsorConfig(false, 5, 7, BigDecimal.valueOf(1000), "default", 1, Duration.ofDays(3));
    }
}
