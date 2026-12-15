package com.uxplima.uxmessentials.economy.application.port;

import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface TaxSink {

    void route(PlayerRef receiver, Money tax);
}
