package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmWorld;
import com.uxplima.uxmessentials.api.view.UxmWorldAccess;

public interface UxmWorldsQuery {

    CompletableFuture<List<UxmWorld>> list();

    CompletableFuture<Optional<UxmWorld>> get(String name);

    boolean isLoaded(String name);

    CompletableFuture<UxmWorldAccess> access(UUID playerId, String worldName);
}
