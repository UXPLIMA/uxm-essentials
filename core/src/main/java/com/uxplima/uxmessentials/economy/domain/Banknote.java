package com.uxplima.uxmessentials.economy.domain;

import java.util.Objects;
import java.util.UUID;

public record Banknote(UUID token, Money money, long createdAt) {

    public Banknote {
        Objects.requireNonNull(token, "token");
        Objects.requireNonNull(money, "money");
    }

    public static Banknote createFresh(Money money) {
        return new Banknote(UUID.randomUUID(), money, System.currentTimeMillis());
    }
}
