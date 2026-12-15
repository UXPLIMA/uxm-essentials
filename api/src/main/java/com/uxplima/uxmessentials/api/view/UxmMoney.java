package com.uxplima.uxmessentials.api.view;

import java.math.BigDecimal;
import java.util.Objects;

public record UxmMoney(String currency, BigDecimal amount) {

    public UxmMoney {
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(amount, "amount");
    }
}
