package com.uxplima.uxmessentials.warps.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record WarpCost(BigDecimal amount, String currencyId) {

    private static final WarpCost FREE = new WarpCost(BigDecimal.ZERO, "default");

    public WarpCost {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyId, "currencyId");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("warp cost must not be negative: " + amount);
        }
    }

    public static WarpCost of(BigDecimal amount) {
        return new WarpCost(amount, "default");
    }

    public static WarpCost of(BigDecimal amount, String currencyId) {
        return new WarpCost(amount, currencyId);
    }

    public static WarpCost free() {
        return FREE;
    }

    public boolean isFree() {
        return amount.signum() == 0;
    }
}
