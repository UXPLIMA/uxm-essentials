package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface UxmVanishActions {

    CompletableFuture<UxmOutcome> setVanished(UUID playerId, boolean vanished);
}
