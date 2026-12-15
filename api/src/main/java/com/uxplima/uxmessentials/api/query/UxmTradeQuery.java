package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.api.view.UxmTrade;

public interface UxmTradeQuery {

    boolean isTrading(UUID playerId);

    Optional<UxmTrade> of(UUID playerId);

    List<UxmTrade> open();
}
