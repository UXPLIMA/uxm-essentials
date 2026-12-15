package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface TradePlaceholders {

    boolean isTrading(PlayerRef who);

    boolean isTradingWith(PlayerRef one, PlayerRef other);
}
