package com.uxplima.uxmessentials.kits.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record KitCost(BigDecimal amount, String currencyId) {

    private static final KitCost FREE = new KitCost(BigDecimal.ZERO, "default");

    public KitCost {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyId, "currencyId");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("kit cost must not be negative: " + amount);
        }
    }

    public static KitCost of(BigDecimal amount) {
        return new KitCost(amount, "default");
    }

    public static KitCost of(BigDecimal amount, String currencyId) {
        return new KitCost(amount, currencyId);
    }

    public static KitCost free() {
        return FREE;
    }

    public boolean isFree() {
        return amount.signum() == 0;
    }
}
