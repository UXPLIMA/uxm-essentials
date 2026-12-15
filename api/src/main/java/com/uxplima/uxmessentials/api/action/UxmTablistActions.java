package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface UxmTablistActions {

    CompletableFuture<UxmOutcome> refresh(UUID playerId);
}
