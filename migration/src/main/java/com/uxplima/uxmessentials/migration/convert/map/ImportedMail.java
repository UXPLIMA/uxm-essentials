package com.uxplima.uxmessentials.migration.convert.map;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record ImportedMail(
        Optional<UUID> senderId,
        String senderName,
        String text,
        Optional<Instant> sentAt,
        Optional<Instant> expiresAt,
        boolean read) {

    public ImportedMail {
        Objects.requireNonNull(senderId, "senderId");
        Objects.requireNonNull(senderName, "senderName");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(sentAt, "sentAt");
        Objects.requireNonNull(expiresAt, "expiresAt");
        if (senderName.isBlank()) {
            throw new IllegalArgumentException("mail sender name must not be blank");
        }
        if (text.isBlank()) {
            throw new IllegalArgumentException("mail text must not be blank");
        }
    }
}
