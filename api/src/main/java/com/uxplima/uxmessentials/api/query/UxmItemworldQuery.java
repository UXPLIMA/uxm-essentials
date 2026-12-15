package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmPowertool;

public interface UxmItemworldQuery {

    CompletableFuture<Optional<UxmPowertool>> powertoolInHand(UUID playerId);

    CompletableFuture<List<UxmPowertool>> powertools(UUID playerId);
}
