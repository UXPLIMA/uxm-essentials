package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record StaffTeleportFrame(
        String originServer,
        UUID requestId,
        UUID actorUuid,
        String actorName,
        UUID subjectUuid,
        String subjectName,
        UUID destinationUuid,
        String destinationName,
        String subjectServer,
        int seeLevel)
        implements NetworkMessage {

    public StaffTeleportFrame {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(requestId, "requestId");
        Objects.requireNonNull(actorUuid, "actorUuid");
        Objects.requireNonNull(actorName, "actorName");
        Objects.requireNonNull(subjectUuid, "subjectUuid");
        Objects.requireNonNull(subjectName, "subjectName");
        Objects.requireNonNull(destinationUuid, "destinationUuid");
        Objects.requireNonNull(destinationName, "destinationName");
        Objects.requireNonNull(subjectServer, "subjectServer");
    }

    @Override
    public MessageType type() {
        return MessageType.STAFF_TELEPORT;
    }
}
