package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record PlayerSkinChanged(String originServer, UUID player) implements NetworkMessage {

    public PlayerSkinChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(player, "player");
    }

    @Override
    public MessageType type() {
        return MessageType.PLAYER_SKIN_CHANGED;
    }
}
