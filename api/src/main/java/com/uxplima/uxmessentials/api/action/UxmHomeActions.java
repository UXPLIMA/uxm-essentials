package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmHome;
import com.uxplima.uxmessentials.api.view.UxmLocation;

public interface UxmHomeActions {

    CompletableFuture<UxmResult<UxmHome>> set(UUID ownerId, int slot, UxmLocation location);

    CompletableFuture<UxmResult<UxmHome>> relocate(UUID ownerId, int slot, UxmLocation location);

    CompletableFuture<UxmOutcome> rename(UUID ownerId, int slot, String label);

    CompletableFuture<UxmOutcome> delete(UUID ownerId, int slot);
}
