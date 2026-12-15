package com.uxplima.uxmessentials.api.query;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmCommandCheck;

public interface UxmCommandControlQuery {

    CompletableFuture<Optional<UxmCommandCheck>> check(UUID playerId, String command);

    CompletableFuture<Boolean> isBlocked(UUID playerId, String command);
}
