package com.uxplima.uxmessentials.teleport.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.domain.RequestDirection;
import com.uxplima.uxmessentials.teleport.domain.RequestId;

public record TeleportRequested(
        RequestId requestId, PlayerRef requester, PlayerRef target, RequestDirection direction, Instant expiresAt)
        implements TeleportEvent {

    public TeleportRequested {
        Objects.requireNonNull(requestId, "requestId");
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(expiresAt, "expiresAt");
    }
}
