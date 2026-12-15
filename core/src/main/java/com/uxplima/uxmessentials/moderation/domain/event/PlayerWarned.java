package com.uxplima.uxmessentials.moderation.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.moderation.domain.Warn;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record PlayerWarned(PlayerRef target, Warn warn, int totalWarnings) implements ModerationEvent {

    public PlayerWarned {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(warn, "warn");
        if (totalWarnings < 1) {
            throw new IllegalArgumentException("totalWarnings must be at least 1 after a warn");
        }
    }
}
