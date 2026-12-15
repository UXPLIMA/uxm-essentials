package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;

public record AllBalancesChanged(String originServer, String currencyId) implements NetworkMessage {

    public AllBalancesChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(currencyId, "currencyId");
    }

    @Override
    public MessageType type() {
        return MessageType.ALL_BALANCES_CHANGED;
    }
}
