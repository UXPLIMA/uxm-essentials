package com.uxplima.uxmessentials.shared.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.message.MessageLine;

public record PlayerNotice(UUID recipient, MessageLine line, Instant at) {

    public PlayerNotice {
        Objects.requireNonNull(recipient, "recipient");
        Objects.requireNonNull(line, "line");
        Objects.requireNonNull(at, "at");
    }
}
