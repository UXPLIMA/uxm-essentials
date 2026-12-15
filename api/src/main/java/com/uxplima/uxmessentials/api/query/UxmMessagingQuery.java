package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import com.uxplima.uxmessentials.api.view.UxmIgnore;
import com.uxplima.uxmessentials.api.view.UxmMail;

public interface UxmMessagingQuery {

    CompletableFuture<List<UxmMail>> mailbox(UUID playerId);

    CompletableFuture<Long> unreadMail(UUID playerId);

    CompletableFuture<List<UxmIgnore>> ignoreList(UUID playerId);

    CompletableFuture<Boolean> ignores(UUID ownerId, UUID otherId);

    boolean acceptsMessages(UUID playerId);

    boolean isSocialSpying(UUID playerId);
}
