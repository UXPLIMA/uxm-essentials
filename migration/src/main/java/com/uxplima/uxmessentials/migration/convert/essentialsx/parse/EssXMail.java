package com.uxplima.uxmessentials.migration.convert.essentialsx.parse;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record EssXMail(
        String message,
        Optional<String> senderName,
        Optional<UUID> senderId,
        Optional<Instant> sentAt,
        Optional<Instant> expiresAt,
        boolean read) {

    public EssXMail {
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(senderName, "senderName");
        Objects.requireNonNull(senderId, "senderId");
        Objects.requireNonNull(sentAt, "sentAt");
        Objects.requireNonNull(expiresAt, "expiresAt");
    }

    public static EssXMail legacy(String message, boolean read) {
        return new EssXMail(message, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), read);
    }
}
