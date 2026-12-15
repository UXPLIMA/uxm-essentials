package com.uxplima.uxmessentials.economy.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record LoanRepaid(String loanId, PlayerRef debtor, Money paid, Money remaining) implements EconomyEvent {

    public LoanRepaid {
        Objects.requireNonNull(loanId, "loanId");
        Objects.requireNonNull(debtor, "debtor");
        Objects.requireNonNull(paid, "paid");
        Objects.requireNonNull(remaining, "remaining");
    }
}
