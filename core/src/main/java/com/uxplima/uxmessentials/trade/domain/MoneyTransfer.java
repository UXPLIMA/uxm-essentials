package com.uxplima.uxmessentials.trade.domain;

import java.math.BigDecimal;
import java.util.Objects;

public record MoneyTransfer(TradeSide payer, String currencyId, BigDecimal amount) {

    public MoneyTransfer {
        Objects.requireNonNull(payer, "payer");
        Objects.requireNonNull(currencyId, "currencyId");
        Objects.requireNonNull(amount, "amount");
        if (currencyId.isBlank()) {
            throw new IllegalArgumentException("currencyId must not be blank");
        }
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("transfer amount must be strictly positive: " + amount);
        }
    }

    public TradeSide recipient() {
        return payer.other();
    }
}
