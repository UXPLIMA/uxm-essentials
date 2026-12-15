package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record PlayerWarpChanged(String originServer, UUID owner) implements NetworkMessage {

    public PlayerWarpChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(owner, "owner");
    }

    @Override
    public MessageType type() {
        return MessageType.PLAYER_WARP_CHANGED;
    }
}
