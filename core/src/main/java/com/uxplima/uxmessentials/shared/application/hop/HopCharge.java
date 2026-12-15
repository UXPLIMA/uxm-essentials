package com.uxplima.uxmessentials.shared.application.hop;

import java.math.BigDecimal;
import java.util.Objects;

public record HopCharge(BigDecimal amount, String currencyId) {

    public HopCharge {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyId, "currencyId");
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("a hop charge must not be negative: " + amount);
        }
    }
}
