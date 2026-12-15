package com.uxplima.uxmessentials.api.action;

import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmLocation;
import com.uxplima.uxmessentials.api.view.UxmWarp;

public interface UxmWarpActions {

    CompletableFuture<UxmResult<UxmWarp>> create(String name, UxmLocation location);

    CompletableFuture<UxmResult<UxmWarp>> move(String name, UxmLocation location);

    CompletableFuture<UxmOutcome> delete(String name);
}
