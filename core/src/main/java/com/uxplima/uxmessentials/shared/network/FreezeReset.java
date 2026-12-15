package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;

public record FreezeReset(String originServer, long clearedAtMillis) implements NetworkMessage {

    public FreezeReset {
        Objects.requireNonNull(originServer, "originServer");
    }

    @Override
    public MessageType type() {
        return MessageType.FREEZE_RESET;
    }
}
