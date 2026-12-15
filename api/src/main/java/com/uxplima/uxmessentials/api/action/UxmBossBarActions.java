package com.uxplima.uxmessentials.api.action;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface UxmBossBarActions {

    CompletableFuture<UxmOutcome> refresh(UUID playerId);

    CompletableFuture<UxmOutcome> hide(UUID playerId);

    CompletableFuture<UxmOutcome> show(UUID playerId);

    CompletableFuture<UxmOutcome> announce(String barId, Duration length);

    CompletableFuture<UxmOutcome> send(UUID playerId, String barId, Duration length);
}
