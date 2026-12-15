package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface UxmSecurityActions {

    CompletableFuture<UxmOutcome> forceVerification(UUID playerId);

    CompletableFuture<UxmOutcome> clearLockout(UUID playerId);
}
