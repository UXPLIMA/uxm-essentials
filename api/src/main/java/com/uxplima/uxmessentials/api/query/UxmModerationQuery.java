package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmSanction;
import com.uxplima.uxmessentials.api.view.UxmSanctionRecord;
import com.uxplima.uxmessentials.api.view.UxmWarn;

public interface UxmModerationQuery {

    CompletableFuture<Optional<UxmSanction>> ban(UUID playerId);

    CompletableFuture<Optional<UxmSanction>> mute(UUID playerId);

    CompletableFuture<Optional<UxmSanction>> jail(UUID playerId);

    CompletableFuture<List<UxmWarn>> warns(UUID playerId);

    CompletableFuture<List<UxmSanctionRecord>> history(UUID playerId, int limit);
}
