package com.uxplima.uxmessentials.ranks.application.port;

import java.math.BigDecimal;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface OwedCredits {

    void owe(PlayerRef who, BigDecimal amount, String currencyId);
}
