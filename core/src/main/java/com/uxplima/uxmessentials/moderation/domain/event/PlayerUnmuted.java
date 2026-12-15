package com.uxplima.uxmessentials.moderation.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record PlayerUnmuted(PlayerRef target, Instant at) implements ModerationEvent {

    public PlayerUnmuted {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(at, "at");
    }
}
