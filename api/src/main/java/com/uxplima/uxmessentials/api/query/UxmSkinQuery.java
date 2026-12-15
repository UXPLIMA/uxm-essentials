package com.uxplima.uxmessentials.api.query;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmSkin;

public interface UxmSkinQuery {

    CompletableFuture<Optional<UxmSkin>> of(UUID playerId);
}
