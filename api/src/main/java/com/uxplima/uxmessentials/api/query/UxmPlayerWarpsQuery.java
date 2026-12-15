package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmPlayerWarp;

public interface UxmPlayerWarpsQuery {

    CompletableFuture<List<UxmPlayerWarp>> listPublic(int page, int pageSize);

    CompletableFuture<Optional<UxmPlayerWarp>> get(String name);

    CompletableFuture<List<UxmPlayerWarp>> ownedBy(UUID ownerId);

    CompletableFuture<Integer> count(UUID ownerId);

    CompletableFuture<Optional<Integer>> limit(UUID ownerId);
}
