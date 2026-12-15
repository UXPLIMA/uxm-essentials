package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record BalanceChanged(String originServer, UUID owner, String currencyId) implements NetworkMessage {

    public BalanceChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(currencyId, "currencyId");
    }

    @Override
    public MessageType type() {
        return MessageType.BALANCE_CHANGED;
    }
}
