package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;

public record WarpChanged(String originServer, String warp) implements NetworkMessage {

    public WarpChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(warp, "warp");
    }

    @Override
    public MessageType type() {
        return MessageType.WARP_CHANGED;
    }
}
