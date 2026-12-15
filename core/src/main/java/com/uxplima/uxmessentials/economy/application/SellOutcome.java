package com.uxplima.uxmessentials.economy.application;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.domain.Money;

public record SellOutcome(boolean sold, Optional<Money> earned) {

    public SellOutcome {
        Objects.requireNonNull(earned, "earned");
        if (sold && earned.isEmpty()) {
            throw new IllegalArgumentException("a completed sale must carry its proceeds");
        }
        if (!sold && earned.isPresent()) {
            throw new IllegalArgumentException("a refused sale carries no proceeds");
        }
    }

    public static SellOutcome sold(Money amount) {
        return new SellOutcome(true, Optional.of(Objects.requireNonNull(amount, "amount")));
    }

    public static SellOutcome refused() {
        return new SellOutcome(false, Optional.empty());
    }
}
