package com.uxplima.uxmessentials.moderation.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.domain.JailState;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record PlayerJailed(PlayerRef target, JailState.Active jail, Instant at) implements ModerationEvent {

    public PlayerJailed {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(jail, "jail");
        Objects.requireNonNull(at, "at");
    }
}
