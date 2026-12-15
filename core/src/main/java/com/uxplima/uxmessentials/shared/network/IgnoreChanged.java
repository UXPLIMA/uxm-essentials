package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record IgnoreChanged(String originServer, UUID owner) implements NetworkMessage {

    public IgnoreChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(owner, "owner");
    }

    @Override
    public MessageType type() {
        return MessageType.IGNORE_CHANGED;
    }
}
