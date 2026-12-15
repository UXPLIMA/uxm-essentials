package com.uxplima.uxmessentials.vaults.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record VaultPayment(BigDecimal amount, String currencyId) {

    public VaultPayment {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyId, "currencyId");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("a vault payment must be positive: " + amount);
        }
        if (currencyId.isBlank()) {
            throw new IllegalArgumentException("a vault payment needs a currency");
        }
    }

    public BigDecimal refundable(BigDecimal configured) {
        Objects.requireNonNull(configured, "configured");
        if (configured.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return configured.min(amount);
    }
}
