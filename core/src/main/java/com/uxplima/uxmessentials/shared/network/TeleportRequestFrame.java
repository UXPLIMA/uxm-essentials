package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record TeleportRequestFrame(
        String originServer,
        UUID requestId,
        UUID requesterUuid,
        String requesterName,
        UUID targetUuid,
        String targetName,
        String targetServer,
        String direction,
        int seeLevel,
        long ttlMillis)
        implements NetworkMessage {

    public TeleportRequestFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(requestId, "requestId");
        Objects.requireNonNull(requesterUuid, "requesterUuid");
        Objects.requireNonNull(requesterName, "requesterName");
        Objects.requireNonNull(targetUuid, "targetUuid");
        Objects.requireNonNull(targetName, "targetName");
        Objects.requireNonNull(targetServer, "targetServer");
        Objects.requireNonNull(direction, "direction");
    }

    @Override
    public MessageType type() {
        return MessageType.TELEPORT_REQUEST;
    }
}
