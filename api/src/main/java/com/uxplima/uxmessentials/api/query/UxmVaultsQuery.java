package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmVault;

public interface UxmVaultsQuery {

    CompletableFuture<List<UxmVault>> list(UUID ownerId);

    CompletableFuture<Optional<UxmVault>> get(UUID ownerId, int index);

    CompletableFuture<Integer> count(UUID ownerId);

    CompletableFuture<Optional<Integer>> limit(UUID ownerId);

    CompletableFuture<Integer> rows(UUID ownerId);
}
