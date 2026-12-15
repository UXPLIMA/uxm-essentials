package com.uxplima.uxmessentials.economy.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record LoanDisbursed(String loanId, PlayerRef debtor, Money principal) implements EconomyEvent {

    public LoanDisbursed {
        Objects.requireNonNull(loanId, "loanId");
        Objects.requireNonNull(debtor, "debtor");
        Objects.requireNonNull(principal, "principal");
    }
}
