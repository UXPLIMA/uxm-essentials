package com.uxplima.uxmessentials.economy.application;

import java.math.BigDecimal;
import java.util.Objects;

public record Worth(BigDecimal amount, String currencyId) {

    public Worth {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyId, "currencyId");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("worth amount must not be negative: " + amount);
        }
    }

    public static Worth of(BigDecimal amount, String currencyId) {
        return new Worth(amount, currencyId);
    }
}
