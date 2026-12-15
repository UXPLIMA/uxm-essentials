package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmLocation;

public interface UxmHologramsActions {

    CompletableFuture<UxmOutcome> create(UUID actorId, String name, UxmLocation where, String firstLine);

    CompletableFuture<UxmOutcome> delete(UUID actorId, String name);

    CompletableFuture<UxmOutcome> move(UUID actorId, String name, UxmLocation where);

    CompletableFuture<UxmOutcome> addLine(UUID actorId, String name, String text);

    CompletableFuture<UxmOutcome> setLine(UUID actorId, String name, int line, String text);

    CompletableFuture<UxmOutcome> removeLine(UUID actorId, String name, int line);

    CompletableFuture<UxmOutcome> setClickCommand(UUID actorId, String name, String command);

    CompletableFuture<UxmOutcome> clearClickCommand(UUID actorId, String name);
}
