package com.uxplima.uxmessentials.trade.application;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.trade.domain.TradeId;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record TradeSignal(TradeId tradeId, TradeSignalType type, PlayerRef from, PlayerRef to, String originServer) {

    public TradeSignal {
        Objects.requireNonNull(tradeId, "tradeId");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(originServer, "originServer");
        if (originServer.isBlank()) {
            throw new IllegalArgumentException("originServer must not be blank");
        }
    }
}
