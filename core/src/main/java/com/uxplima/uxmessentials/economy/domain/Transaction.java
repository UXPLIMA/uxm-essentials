package com.uxplima.uxmessentials.economy.domain;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record Transaction(TransactionId id, PlayerRef owner, Kind kind, Money amount, Money resulting, Instant at) {

    public Transaction {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(resulting, "resulting");
        Objects.requireNonNull(at, "at");
        if (!amount.currency().equals(resulting.currency())) {
            throw new IllegalArgumentException("transaction amount and resulting balance must share a currency");
        }
    }

    public static Transaction credit(PlayerRef owner, Money amount, Money resulting, Instant at) {
        return new Transaction(TransactionId.random(), owner, Kind.CREDIT, amount, resulting, at);
    }

    public static Transaction debit(PlayerRef owner, Money amount, Money resulting, Instant at) {
        return new Transaction(TransactionId.random(), owner, Kind.DEBIT, amount, resulting, at);
    }

    public enum Kind {
        CREDIT,
        DEBIT
    }
}
