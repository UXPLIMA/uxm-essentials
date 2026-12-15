package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record PlayerNoticesKept(String originServer, UUID recipient) implements NetworkMessage {

    public PlayerNoticesKept {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(recipient, "recipient");
    }

    @Override
    public MessageType type() {
        return MessageType.PLAYER_NOTICES_KEPT;
    }
}
