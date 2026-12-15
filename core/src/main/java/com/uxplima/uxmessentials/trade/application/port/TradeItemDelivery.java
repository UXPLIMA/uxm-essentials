package com.uxplima.uxmessentials.trade.application.port;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface TradeItemDelivery {

    boolean isOnline(PlayerRef player);

    void deliver(PlayerRef player, String itemData);
}
