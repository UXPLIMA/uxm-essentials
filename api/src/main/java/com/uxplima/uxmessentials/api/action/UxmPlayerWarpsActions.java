package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmLocation;

public interface UxmPlayerWarpsActions {

    CompletableFuture<UxmOutcome> create(UUID actorId, String name, UxmLocation where);

    CompletableFuture<UxmOutcome> relocate(UUID actorId, String name, UxmLocation where);

    CompletableFuture<UxmOutcome> rename(UUID actorId, String name, String newName);

    CompletableFuture<UxmOutcome> archive(UUID actorId, String name);

    CompletableFuture<UxmOutcome> restore(UUID actorId, String name);

    CompletableFuture<UxmOutcome> delete(UUID actorId, String name);
}
