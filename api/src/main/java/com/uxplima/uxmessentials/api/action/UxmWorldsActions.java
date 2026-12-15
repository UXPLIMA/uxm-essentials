package com.uxplima.uxmessentials.api.action;

import java.util.concurrent.CompletableFuture;

public interface UxmWorldsActions {

    CompletableFuture<UxmOutcome> load(String worldName);

    CompletableFuture<UxmOutcome> unload(String worldName);

    CompletableFuture<UxmOutcome> unload(String worldName, boolean save);
}
