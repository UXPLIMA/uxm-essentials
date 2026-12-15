package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record WorldChanged(String originServer, UUID changeId, String server, String world) implements NetworkMessage {

    public static final String SEVERAL = "*";

    public WorldChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(changeId, "changeId");
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(world, "world");
    }

    @Override
    public MessageType type() {
        return MessageType.WORLD_CHANGED;
    }
}
