package com.uxplima.uxmessentials.communication.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record BroadcastOptOutToggled(PlayerRef subject, boolean optedOut, Instant at) implements CommunicationEvent {

    public BroadcastOptOutToggled {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(at, "at");
    }
}
