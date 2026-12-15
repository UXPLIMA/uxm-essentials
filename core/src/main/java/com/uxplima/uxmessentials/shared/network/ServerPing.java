package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;

public record ServerPing(String originServer, long epochMillis, long bootNonce) implements NetworkMessage {

    public static final long NO_NONCE = 0L;

    public ServerPing {
        Objects.requireNonNull(originServer, "originServer");
    }

    @Override
    public MessageType type() {
        return MessageType.SERVER_PING;
    }
}
