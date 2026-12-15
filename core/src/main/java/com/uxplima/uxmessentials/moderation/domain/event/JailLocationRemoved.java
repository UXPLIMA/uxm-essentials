package com.uxplima.uxmessentials.moderation.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record JailLocationRemoved(String jail, PlayerRef removedBy, Instant at) implements ModerationEvent {

    public JailLocationRemoved {
        Objects.requireNonNull(jail, "jail");
        Objects.requireNonNull(removedBy, "removedBy");
        Objects.requireNonNull(at, "at");
    }
}
