package com.uxplima.uxmessentials.trade.domain;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record TradeOffer(List<OfferedItem> items, Map<String, BigDecimal> money, long experience) {

    private static final TradeOffer EMPTY = new TradeOffer(List.of(), Map.of(), 0L);

    public TradeOffer {
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(money, "money");
        items = List.copyOf(items);
        money = Map.copyOf(money);
        for (Map.Entry<String, BigDecimal> entry : money.entrySet()) {
            if (entry.getKey().isBlank()) {
                throw new IllegalArgumentException("money currency id must not be blank");
            }
            if (entry.getValue().signum() < 0) {
                throw new IllegalArgumentException(
                        "money amount must not be negative for currency " + entry.getKey() + ": " + entry.getValue());
            }
        }
        if (experience < 0) {
            throw new IllegalArgumentException("experience must not be negative: " + experience);
        }
    }

    public TradeOffer(List<OfferedItem> items, Map<String, BigDecimal> money) {
        this(items, money, 0L);
    }

    public static TradeOffer empty() {
        return EMPTY;
    }

    public boolean isEmpty() {
        return items.isEmpty() && money.isEmpty() && experience == 0L;
    }
}
