package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmNpc;

public interface UxmNpcQuery {

    CompletableFuture<List<UxmNpc>> list();

    CompletableFuture<Optional<UxmNpc>> get(String name);

    CompletableFuture<Boolean> exists(String name);

    CompletableFuture<List<UxmNpc>> ownedBy(UUID ownerId);
}
