package com.uxplima.uxmessentials.moderation.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record PlayerUnjailed(PlayerRef target, Instant at) implements ModerationEvent {

    public PlayerUnjailed {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(at, "at");
    }
}
