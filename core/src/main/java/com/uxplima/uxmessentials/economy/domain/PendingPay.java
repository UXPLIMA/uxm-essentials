package com.uxplima.uxmessentials.economy.domain;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record PendingPay(PlayerRef payer, PlayerRef target, Money amount, Instant stagedAt) {

    public PendingPay {
        Objects.requireNonNull(payer, "payer");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(stagedAt, "stagedAt");
    }

    public boolean matches(PlayerRef target, Money amount) {
        return this.target.equals(Objects.requireNonNull(target, "target"))
                && this.amount.equals(Objects.requireNonNull(amount, "amount"));
    }
}
