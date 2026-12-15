package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record MuteChanged(String originServer, UUID target) implements NetworkMessage {

    public MuteChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(target, "target");
    }

    @Override
    public MessageType type() {
        return MessageType.MUTE_CHANGED;
    }
}
