package com.uxplima.uxmessentials.teleport.application.port;

import java.util.List;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.domain.RequestId;
import com.uxplima.uxmessentials.teleport.domain.TeleportRequest;

public interface RequestRegistry {

    void store(TeleportRequest request);

    Optional<TeleportRequest> byId(RequestId id);

    List<TeleportRequest> pendingFor(PlayerRef target);

    Optional<TeleportRequest> outgoing(PlayerRef requester);

    void remove(RequestId id);
}
