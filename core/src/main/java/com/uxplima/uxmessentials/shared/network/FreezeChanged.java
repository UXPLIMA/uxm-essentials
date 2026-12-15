package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record FreezeChanged(
        String originServer,
        UUID frameId,
        UUID target,
        String targetName,
        boolean frozen,
        long changedAtMillis,
        String heldOn)
        implements NetworkMessage {

    public FreezeChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(frameId, "frameId");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(targetName, "targetName");
        Objects.requireNonNull(heldOn, "heldOn");
    }

    public FreezeChanged(
            String originServer, UUID frameId, UUID target, String targetName, boolean frozen, long changedAtMillis) {
        this(originServer, frameId, target, targetName, frozen, changedAtMillis, originServer);
    }

    @Override
    public MessageType type() {
        return MessageType.FREEZE_CHANGED;
    }
}
