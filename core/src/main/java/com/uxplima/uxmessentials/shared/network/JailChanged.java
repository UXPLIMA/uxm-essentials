package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record JailChanged(String originServer, UUID frameId, UUID target, boolean jailed) implements NetworkMessage {

    public JailChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(frameId, "frameId");
        Objects.requireNonNull(target, "target");
    }

    @Override
    public MessageType type() {
        return MessageType.JAIL_CHANGED;
    }
}
