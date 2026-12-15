package com.uxplima.uxmessentials.api.view;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record UxmMail(
        long id,
        UUID recipientId,
        Optional<UUID> senderId,
        String senderName,
        String body,
        Instant sentAt,
        boolean read) {

    public UxmMail {
        Objects.requireNonNull(recipientId, "recipientId");
        Objects.requireNonNull(senderId, "senderId");
        Objects.requireNonNull(senderName, "senderName");
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(sentAt, "sentAt");
    }

    public boolean fromPlayer() {
        return senderId.isPresent();
    }
}
