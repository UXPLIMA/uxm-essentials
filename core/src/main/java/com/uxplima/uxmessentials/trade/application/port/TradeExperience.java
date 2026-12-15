package com.uxplima.uxmessentials.trade.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface TradeExperience {

    long available(PlayerRef who);

    boolean withdraw(PlayerRef who, long points);

    void deposit(PlayerRef who, long points);
}
