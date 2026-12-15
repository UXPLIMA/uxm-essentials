package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;

public record GuardChanged(String originServer, String scope, String world, String region) implements NetworkMessage {

    public GuardChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(scope, "scope");
        Objects.requireNonNull(world, "world");
        Objects.requireNonNull(region, "region");
    }

    @Override
    public MessageType type() {
        return MessageType.GUARD_CHANGED;
    }
}
