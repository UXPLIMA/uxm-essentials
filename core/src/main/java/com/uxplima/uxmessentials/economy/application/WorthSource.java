package com.uxplima.uxmessentials.economy.application;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

public interface WorthSource {

    Optional<Worth> unitPrice(String material);

    default Optional<Worth> stackValue(String material, int amount) {
        Objects.requireNonNull(material, "material");
        if (amount < 0) {
            throw new IllegalArgumentException("amount must not be negative: " + amount);
        }
        return unitPrice(material)
                .map(worth -> Worth.of(worth.amount().multiply(BigDecimal.valueOf(amount)), worth.currencyId()));
    }
}
