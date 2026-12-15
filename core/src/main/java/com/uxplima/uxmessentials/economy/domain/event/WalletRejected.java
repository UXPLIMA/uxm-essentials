package com.uxplima.uxmessentials.economy.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.EconomyError;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record WalletRejected(PlayerRef owner, Money requested, Money available, EconomyError reason, Instant occurredAt)
        implements EconomyEvent {

    public WalletRejected {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(requested, "requested");
        Objects.requireNonNull(available, "available");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(occurredAt, "occurredAt");
    }
}
