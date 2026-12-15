package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface UxmRanksActions {

    CompletableFuture<UxmOutcome> rankUp(UUID playerId);

    CompletableFuture<UxmOutcome> setRank(UUID playerId, String rankId);

    CompletableFuture<UxmOutcome> prestige(UUID playerId);
}
