package com.uxplima.uxmessentials.api.view;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record UxmTeleportRequest(
        UUID requesterId,
        String requesterName,
        UUID targetId,
        String targetName,
        UxmTeleportRequestDirection direction,
        Instant expiresAt) {

    public UxmTeleportRequest {
        Objects.requireNonNull(requesterId, "requesterId");
        Objects.requireNonNull(requesterName, "requesterName");
        Objects.requireNonNull(targetId, "targetId");
        Objects.requireNonNull(targetName, "targetName");
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(expiresAt, "expiresAt");
    }

    public UUID moverId() {
        return direction == UxmTeleportRequestDirection.TO_TARGET ? requesterId : targetId;
    }

    public UUID anchorId() {
        return direction == UxmTeleportRequestDirection.TO_TARGET ? targetId : requesterId;
    }
}
