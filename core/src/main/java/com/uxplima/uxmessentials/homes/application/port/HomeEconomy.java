package com.uxplima.uxmessentials.homes.application.port;

import java.math.BigDecimal;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface HomeEconomy {

    boolean canAfford(PlayerRef who, BigDecimal amount, String currencyId);

    Optional<String> debit(PlayerRef who, BigDecimal amount, String currencyId);

    boolean refund(PlayerRef who, BigDecimal amount, String currencyId);
}
