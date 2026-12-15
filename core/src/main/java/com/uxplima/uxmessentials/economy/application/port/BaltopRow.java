package com.uxplima.uxmessentials.economy.application.port;

import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record BaltopRow(PlayerRef owner, Money balance) {

    public BaltopRow {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(balance, "balance");
    }
}
