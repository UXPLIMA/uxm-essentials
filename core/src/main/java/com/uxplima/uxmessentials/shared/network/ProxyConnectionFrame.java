package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record ProxyConnectionFrame(
        String originServer, UUID frameId, UUID player, UUID connection, String server, boolean switched)
        implements NetworkMessage {

    public static final String PROXY = "uxmessentials-velocity";

    public ProxyConnectionFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(frameId, "frameId");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(server, "server");
    }

    @Override
    public MessageType type() {
        return MessageType.PROXY_CONNECTION;
    }
}
