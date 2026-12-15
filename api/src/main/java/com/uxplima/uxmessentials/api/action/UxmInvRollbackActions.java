package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmRestoreDelivery;

public interface UxmInvRollbackActions {

    CompletableFuture<UxmOutcome> restore(UUID playerId, UUID snapshotId);

    CompletableFuture<UxmResult<UxmRestoreDelivery>> restoreOrKeep(UUID playerId, UUID snapshotId);
}
