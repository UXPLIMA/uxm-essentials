package com.uxplima.uxmessentials.api.query;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface UxmScoreboardQuery {

    CompletableFuture<Optional<Boolean>> hidden(UUID playerId);

    default CompletableFuture<Optional<String>> activeBoard(UUID playerId) {
        return CompletableFuture.completedFuture(Optional.empty());
    }

    default CompletableFuture<Optional<Boolean>> yielded(UUID playerId) {
        return CompletableFuture.completedFuture(Optional.empty());
    }
}
