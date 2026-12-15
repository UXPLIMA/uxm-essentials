package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;

public record NpcChanged(String originServer, String name) implements NetworkMessage {

    public NpcChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(name, "name");
    }

    @Override
    public MessageType type() {
        return MessageType.NPC_CHANGED;
    }
}
