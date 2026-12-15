package com.uxplima.uxmessentials.communication.domain.event;

import java.time.Instant;
import java.util.Objects;

public record AnnouncerReloaded(int lineCount, Instant at) implements CommunicationEvent {

    public AnnouncerReloaded {
        Objects.requireNonNull(at, "at");
        if (lineCount < 0) {
            throw new IllegalArgumentException("lineCount must not be negative: " + lineCount);
        }
    }
}
