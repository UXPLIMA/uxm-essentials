package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface UxmPresenceActions {

    CompletableFuture<UxmOutcome> setAfk(UUID playerId, boolean away);

    CompletableFuture<UxmOutcome> setAfk(UUID playerId, String reason);
}
