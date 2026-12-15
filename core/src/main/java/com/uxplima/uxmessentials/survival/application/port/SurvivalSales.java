package com.uxplima.uxmessentials.survival.application.port;

import java.math.BigDecimal;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface SurvivalSales {

    boolean credit(PlayerRef who, BigDecimal amount);

    default String format(BigDecimal amount) {
        return amount.stripTrailingZeros().toPlainString();
    }
}
