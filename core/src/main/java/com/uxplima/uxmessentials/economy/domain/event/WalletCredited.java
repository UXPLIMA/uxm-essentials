package com.uxplima.uxmessentials.economy.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.Transaction;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record WalletCredited(
        PlayerRef owner, Money amount, Money resulting, Transaction transaction, Instant occurredAt, boolean counted)
        implements EconomyEvent {

    public WalletCredited {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(resulting, "resulting");
        Objects.requireNonNull(transaction, "transaction");
        Objects.requireNonNull(occurredAt, "occurredAt");
    }

    public WalletCredited(PlayerRef owner, Money amount, Money resulting, Transaction transaction, Instant occurredAt) {
        this(owner, amount, resulting, transaction, occurredAt, true);
    }
}
