package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record TradeSignalFrame(
        String originServer, UUID tradeId, String signal, UUID fromUuid, String fromName, UUID toUuid, String toName)
        implements NetworkMessage {

    public TradeSignalFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(tradeId, "tradeId");
        Objects.requireNonNull(signal, "signal");
        Objects.requireNonNull(fromUuid, "fromUuid");
        Objects.requireNonNull(fromName, "fromName");
        Objects.requireNonNull(toUuid, "toUuid");
        Objects.requireNonNull(toName, "toName");
    }

    @Override
    public MessageType type() {
        return MessageType.TRADE_SIGNAL;
    }
}
