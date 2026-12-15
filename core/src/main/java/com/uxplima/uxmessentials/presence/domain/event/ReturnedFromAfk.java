package com.uxplima.uxmessentials.presence.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record ReturnedFromAfk(PlayerRef subject, Instant at) implements PresenceEvent {

    public ReturnedFromAfk {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(at, "at");
    }
}
