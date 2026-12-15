package com.uxplima.uxmessentials.api.query;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface UxmBossBarQuery {

    List<String> bars();

    CompletableFuture<Optional<Boolean>> hidden(UUID playerId);

    CompletableFuture<List<String>> shown(UUID playerId);

    CompletableFuture<Optional<Duration>> remaining(UUID playerId, String barId);
}
