package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface UxmScoreboardActions {

    CompletableFuture<UxmOutcome> refresh(UUID playerId);

    CompletableFuture<UxmOutcome> hide(UUID playerId);

    CompletableFuture<UxmOutcome> show(UUID playerId);
}
