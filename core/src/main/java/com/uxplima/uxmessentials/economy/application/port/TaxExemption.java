package com.uxplima.uxmessentials.economy.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface TaxExemption {

    boolean isExempt(PlayerRef payer);
}
