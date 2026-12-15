package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;

public record HologramChanged(String originServer, String name) implements NetworkMessage {

    public HologramChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(name, "name");
    }

    @Override
    public MessageType type() {
        return MessageType.HOLOGRAM_CHANGED;
    }
}
