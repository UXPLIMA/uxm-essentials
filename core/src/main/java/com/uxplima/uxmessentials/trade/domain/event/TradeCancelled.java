package com.uxplima.uxmessentials.trade.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.domain.TradeId;

public record TradeCancelled(TradeId id, PlayerRef initiator, PlayerRef partner) implements TradeEvent {

    public TradeCancelled {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(initiator, "initiator");
        Objects.requireNonNull(partner, "partner");
    }
}
