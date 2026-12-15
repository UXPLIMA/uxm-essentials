package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmLocation;

public interface UxmNpcActions {

    CompletableFuture<UxmOutcome> create(UUID actorId, String name, UxmLocation where);

    CompletableFuture<UxmOutcome> delete(UUID actorId, String name);

    CompletableFuture<UxmOutcome> move(UUID actorId, String name, UxmLocation where);

    CompletableFuture<UxmOutcome> setSkin(UUID actorId, String name, String skinOwner);

    CompletableFuture<UxmOutcome> clearSkin(UUID actorId, String name);

    CompletableFuture<UxmOutcome> setDisplayName(UUID actorId, String name, String displayName);

    CompletableFuture<UxmOutcome> hideDisplayName(UUID actorId, String name);

    CompletableFuture<UxmOutcome> clearDisplayName(UUID actorId, String name);

    CompletableFuture<UxmOutcome> setClickCommand(UUID actorId, String name, String command);

    CompletableFuture<UxmOutcome> clearClickCommand(UUID actorId, String name);
}
