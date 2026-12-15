package com.uxplima.uxmessentials.teleport.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.domain.RequestId;

public record TeleportRequestExpired(RequestId requestId, PlayerRef requester, PlayerRef target)
        implements TeleportEvent {

    public TeleportRequestExpired {
        Objects.requireNonNull(requestId, "requestId");
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(target, "target");
    }
}
