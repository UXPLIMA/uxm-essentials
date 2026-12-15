package com.uxplima.uxmessentials.ranks.application.port;

import java.math.BigDecimal;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface RankEconomy {

    boolean canAfford(PlayerRef who, BigDecimal amount, String currencyId);

    boolean withdraw(PlayerRef who, BigDecimal amount, String currencyId);

    boolean deposit(PlayerRef who, BigDecimal amount, String currencyId);

    default String format(BigDecimal amount, String currencyId) {
        return amount.toPlainString();
    }
}
