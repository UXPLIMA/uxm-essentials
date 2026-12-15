package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmWarp;

public interface UxmWarpsQuery {

    CompletableFuture<List<UxmWarp>> list();

    CompletableFuture<Optional<UxmWarp>> get(String name);

    CompletableFuture<List<UxmWarp>> visibleTo(UUID playerId);

    CompletableFuture<Boolean> exists(String name);

    CompletableFuture<Double> averageRating(String name);
}
