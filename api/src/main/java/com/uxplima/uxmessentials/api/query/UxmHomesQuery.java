package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmHome;

public interface UxmHomesQuery {

    CompletableFuture<List<UxmHome>> list(UUID playerId);

    CompletableFuture<Optional<UxmHome>> get(UUID playerId, int slot);

    CompletableFuture<Integer> count(UUID playerId);

    CompletableFuture<Optional<Integer>> limit(UUID playerId);
}
