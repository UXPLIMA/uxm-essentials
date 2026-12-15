package com.uxplima.uxmessentials.worlds.application.port;

import java.math.BigDecimal;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface WorldEntryFee {

    boolean canAfford(PlayerRef who, BigDecimal amount);

    boolean charge(PlayerRef who, BigDecimal amount);

    String currencyId();

    boolean refund(PlayerRef who, BigDecimal amount, String currencyId);
}
