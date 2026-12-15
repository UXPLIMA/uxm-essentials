package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmLocation;

public interface UxmTeleportActions {

    CompletableFuture<UxmOutcome> teleport(UUID playerId, UxmLocation location);

    CompletableFuture<UxmOutcome> back(UUID playerId);
}
