package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmGameMode;

public interface UxmPlayerStateActions {

    CompletableFuture<UxmOutcome> setGodMode(UUID playerId, boolean enabled);

    CompletableFuture<UxmOutcome> setFlying(UUID playerId, boolean enabled);

    CompletableFuture<UxmOutcome> setGameMode(UUID playerId, UxmGameMode mode);

    CompletableFuture<UxmOutcome> setWalkSpeed(UUID playerId, float multiplier);

    CompletableFuture<UxmOutcome> setFlySpeed(UUID playerId, float multiplier);

    CompletableFuture<UxmOutcome> heal(UUID playerId);

    CompletableFuture<UxmOutcome> feed(UUID playerId);
}
