package com.uxplima.uxmessentials.homes.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record HomeCost(BigDecimal amount, String currencyId) {

    private static final HomeCost FREE = new HomeCost(BigDecimal.ZERO, "default");

    public HomeCost {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyId, "currencyId");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("home cost must not be negative: " + amount);
        }
    }

    public static HomeCost of(BigDecimal amount) {
        return new HomeCost(amount, "default");
    }

    public static HomeCost of(BigDecimal amount, String currencyId) {
        return new HomeCost(amount, currencyId);
    }

    public static HomeCost free() {
        return FREE;
    }

    public boolean isFree() {
        return amount.signum() == 0;
    }
}
