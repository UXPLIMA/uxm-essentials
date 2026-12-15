package com.uxplima.uxmessentials.economy.application;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;

public record SellAllOutcome(Map<String, Integer> sold, Map<Currency, Money> proceeds) {

    public SellAllOutcome {
        Objects.requireNonNull(sold, "sold");
        Objects.requireNonNull(proceeds, "proceeds");
        sold = Map.copyOf(sold);
        proceeds = Map.copyOf(proceeds);
        if (sold.isEmpty() != proceeds.isEmpty()) {
            throw new IllegalArgumentException("a completed sale carries both its items and its proceeds");
        }
    }

    public static SellAllOutcome sold(Map<String, Integer> sold, Map<Currency, Money> proceeds) {
        return new SellAllOutcome(sold, proceeds);
    }

    public static SellAllOutcome refused() {
        return new SellAllOutcome(Map.of(), Map.of());
    }

    public java.util.Optional<Money> earned() {
        if (proceeds.size() != 1) {
            return java.util.Optional.empty();
        }
        return proceeds.values().stream().findFirst();
    }

    public Map<Currency, Money> perCurrency() {
        return new LinkedHashMap<>(proceeds);
    }
}
