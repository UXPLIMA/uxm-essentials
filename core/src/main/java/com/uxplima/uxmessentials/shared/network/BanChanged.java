package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record BanChanged(String originServer, UUID target) implements NetworkMessage {

    public BanChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(target, "target");
    }

    @Override
    public MessageType type() {
        return MessageType.BAN_CHANGED;
    }
}
