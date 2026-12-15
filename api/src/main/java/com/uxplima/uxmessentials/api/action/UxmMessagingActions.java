package com.uxplima.uxmessentials.api.action;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface UxmMessagingActions {

    CompletableFuture<UxmOutcome> sendMessage(UUID senderId, UUID recipientId, String body);

    CompletableFuture<UxmOutcome> sendMail(UUID senderId, UUID recipientId, String body);

    CompletableFuture<UxmOutcome> sendMail(UUID recipientId, String body);
}
