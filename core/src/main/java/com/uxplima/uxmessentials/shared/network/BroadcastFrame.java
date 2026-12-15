package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record BroadcastFrame(String originServer, UUID broadcastId, String body) implements NetworkMessage {

    public BroadcastFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(broadcastId, "broadcastId");
        Objects.requireNonNull(body, "body");
    }

    @Override
    public MessageType type() {
        return MessageType.BROADCAST;
    }
}
