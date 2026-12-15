package com.uxplima.uxmessentials.trade.domain;

import java.util.Objects;
import java.util.UUID;

public record TradeId(UUID value) {

    public TradeId {
        Objects.requireNonNull(value, "value");
    }

    public static TradeId newId() {
        return new TradeId(UUID.randomUUID());
    }

    public static TradeId fromString(String value) {
        Objects.requireNonNull(value, "value");
        return new TradeId(UUID.fromString(value));
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
