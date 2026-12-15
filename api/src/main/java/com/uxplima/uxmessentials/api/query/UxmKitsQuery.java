package com.uxplima.uxmessentials.api.query;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmKit;

public interface UxmKitsQuery {

    List<UxmKit> list();

    Optional<UxmKit> get(String kitId);

    CompletableFuture<Optional<Duration>> cooldownRemaining(UUID playerId, String kitId);

    CompletableFuture<Boolean> canClaim(UUID playerId, String kitId);

    CompletableFuture<List<UxmKit>> claimableBy(UUID playerId);
}
