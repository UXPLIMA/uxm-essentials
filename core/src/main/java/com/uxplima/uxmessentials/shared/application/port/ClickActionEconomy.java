package com.uxplima.uxmessentials.shared.application.port;

import java.math.BigDecimal;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface ClickActionEconomy {

    boolean withdraw(PlayerRef who, BigDecimal amount, String currencyId);
}
