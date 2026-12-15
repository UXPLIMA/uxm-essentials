package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface UxmKitActions {

    CompletableFuture<UxmOutcome> give(UUID playerId, String kitId);

    CompletableFuture<UxmOutcome> claim(UUID playerId, String kitId);
}
