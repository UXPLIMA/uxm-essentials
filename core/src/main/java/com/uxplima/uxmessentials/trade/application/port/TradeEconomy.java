package com.uxplima.uxmessentials.trade.application.port;

import java.math.BigDecimal;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface TradeEconomy {

    boolean canAfford(PlayerRef who, BigDecimal amount, String currencyId);

    boolean transfer(PlayerRef from, PlayerRef to, BigDecimal amount, String currencyId);

    boolean withdraw(PlayerRef who, BigDecimal amount, String currencyId);

    void deposit(PlayerRef who, BigDecimal amount, String currencyId);
}
