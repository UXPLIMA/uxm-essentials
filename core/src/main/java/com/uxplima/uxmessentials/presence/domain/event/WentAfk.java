package com.uxplima.uxmessentials.presence.domain.event;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record WentAfk(PlayerRef subject, Optional<String> reason, boolean automatic, Instant at)
        implements PresenceEvent {

    public WentAfk {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(at, "at");
    }
}
