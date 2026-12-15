package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record JailHopFailed(String originServer, UUID frameId, UUID target, String targetName, String jail)
        implements NetworkMessage {

    public JailHopFailed {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(frameId, "frameId");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(targetName, "targetName");
        Objects.requireNonNull(jail, "jail");
    }

    @Override
    public MessageType type() {
        return MessageType.JAIL_HOP_FAILED;
    }
}
