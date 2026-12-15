package com.uxplima.uxmessentials.playerwarps.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record WarpEarnings(BigDecimal amount, String currencyId) {

    public WarpEarnings {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyId, "currencyId");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("warp earnings must not be negative: " + amount);
        }
    }

    public static WarpEarnings zero(String currencyId) {
        return new WarpEarnings(BigDecimal.ZERO, currencyId);
    }

    public static WarpEarnings of(BigDecimal amount, String currencyId) {
        return new WarpEarnings(amount, currencyId);
    }

    public boolean isZero() {
        return amount.signum() == 0;
    }

    public WarpEarnings plus(BigDecimal delta) {
        Objects.requireNonNull(delta, "delta");
        return new WarpEarnings(amount.add(delta), currencyId);
    }
}
