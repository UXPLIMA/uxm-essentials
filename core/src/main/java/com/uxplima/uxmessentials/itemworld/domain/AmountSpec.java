package com.uxplima.uxmessentials.itemworld.domain;

import java.util.Optional;

public record AmountSpec(int amount) {

    public static final int DEFAULT_CAP = 2304;

    public AmountSpec {
        if (amount < 1) {
            throw new IllegalArgumentException("amount must be positive: " + amount);
        }
    }

    public static Optional<AmountSpec> of(int requested, int cap) {
        int effectiveCap = cap < 1 ? DEFAULT_CAP : cap;
        if (requested < 1 || requested > effectiveCap) {
            return Optional.empty();
        }
        return Optional.of(new AmountSpec(requested));
    }
}
