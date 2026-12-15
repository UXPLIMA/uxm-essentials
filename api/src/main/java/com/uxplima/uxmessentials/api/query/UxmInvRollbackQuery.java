package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmSnapshot;

public interface UxmInvRollbackQuery {

    CompletableFuture<List<UxmSnapshot>> of(UUID playerId);
}
