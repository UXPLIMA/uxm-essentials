package com.uxplima.uxmessentials.economy.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.SweepKind;
import com.uxplima.uxmessentials.economy.domain.SweepScope;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record BalancesSwept(
        String sweepId,
        SweepKind kind,
        SweepScope scope,
        Money amount,
        int accounts,
        int skipped,
        PlayerRef actor,
        Instant occurredAt)
        implements EconomyEvent {

    public BalancesSwept {
        Objects.requireNonNull(sweepId, "sweepId");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(occurredAt, "occurredAt");
    }
}
