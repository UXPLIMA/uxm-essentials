package com.uxplima.uxmessentials.api.query;

import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmPlayerMatch;

public interface UxmPlayersQuery {

    CompletableFuture<UxmPlayerMatch> byName(String name);
}
