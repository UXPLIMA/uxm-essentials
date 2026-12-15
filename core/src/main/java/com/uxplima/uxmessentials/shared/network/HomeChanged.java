package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record HomeChanged(String originServer, UUID owner) implements NetworkMessage {

    public HomeChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(owner, "owner");
    }

    @Override
    public MessageType type() {
        return MessageType.HOME_CHANGED;
    }
}
