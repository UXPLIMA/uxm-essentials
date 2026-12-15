package com.uxplima.uxmessentials.messaging.domain;

import java.util.Objects;

public record MessageBody(String value) {

    public static final int MAX_LENGTH = 256;

    public MessageBody {
        Objects.requireNonNull(value, "value");
    }

    public static MessageBody of(String raw) {
        Objects.requireNonNull(raw, "raw");
        String trimmed = raw.strip();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("message body must not be blank");
        }
        if (trimmed.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("message body must be at most " + MAX_LENGTH + " characters");
        }
        return new MessageBody(trimmed);
    }

    @Override
    public String toString() {
        return value;
    }
}
