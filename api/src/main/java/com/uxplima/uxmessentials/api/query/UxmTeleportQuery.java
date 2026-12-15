package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.api.view.UxmBackPoint;
import com.uxplima.uxmessentials.api.view.UxmTeleportRequest;

public interface UxmTeleportQuery {

    List<UxmTeleportRequest> pendingFor(UUID playerId);

    Optional<UxmTeleportRequest> outgoingFrom(UUID playerId);

    Optional<UxmBackPoint> backPoint(UUID playerId);
}
