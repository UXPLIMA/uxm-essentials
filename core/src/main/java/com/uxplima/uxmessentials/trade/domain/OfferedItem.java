package com.uxplima.uxmessentials.trade.domain;

import java.util.Objects;

public record OfferedItem(String handle, int amount) {

    public OfferedItem {
        Objects.requireNonNull(handle, "handle");
        if (handle.isBlank()) {
            throw new IllegalArgumentException("offered item handle must not be blank");
        }
        if (amount < 1) {
            throw new IllegalArgumentException("offered item amount must be at least 1: " + amount);
        }
    }
}
