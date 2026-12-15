package com.uxplima.uxmessentials.api.query;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmPlaytime;

public interface UxmPlaytimeQuery {

    CompletableFuture<UxmPlaytime> of(UUID playerId);
}
