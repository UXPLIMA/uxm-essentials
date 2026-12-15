package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface UxmVaultsActions {

    CompletableFuture<UxmOutcome> open(UUID ownerId, int index);

    CompletableFuture<UxmOutcome> delete(UUID ownerId, int index);

    CompletableFuture<UxmOutcome> rename(UUID ownerId, int index, String name);

    CompletableFuture<UxmOutcome> clearName(UUID ownerId, int index);

    CompletableFuture<UxmOutcome> setIcon(UUID ownerId, int index, String material);

    CompletableFuture<UxmOutcome> clearIcon(UUID ownerId, int index);
}
