package com.uxplima.uxmessentials.kits.application.port;

import java.math.BigDecimal;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface KitEconomy {

    boolean canAfford(PlayerRef who, BigDecimal amount, String currencyId);

    boolean withdraw(PlayerRef who, BigDecimal amount, String currencyId);

    boolean deposit(PlayerRef who, BigDecimal amount, String currencyId);
}
