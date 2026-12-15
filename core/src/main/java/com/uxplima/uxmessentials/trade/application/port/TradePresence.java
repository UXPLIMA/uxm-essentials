package com.uxplima.uxmessentials.trade.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface TradePresence {

    Optional<PlayerRef> onlineByName(String name);

    boolean isOnline(UUID player);

    boolean isTrading(UUID player);
}
