package com.uxplima.uxmessentials.warps.application.port;

import java.math.BigDecimal;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface WarpEconomy {

    boolean canAfford(PlayerRef who, BigDecimal amount, String currencyId);

    Optional<String> debit(PlayerRef who, BigDecimal amount, String currencyId);

    boolean refund(PlayerRef who, BigDecimal amount, String currencyId);
}
