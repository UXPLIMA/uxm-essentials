package com.uxplima.uxmessentials.economy.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record BankDeposited(String bankId, PlayerRef player, Money amount, Money bankBalance) implements EconomyEvent {

    public BankDeposited {
        Objects.requireNonNull(bankId, "bankId");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(bankBalance, "bankBalance");
    }
}
