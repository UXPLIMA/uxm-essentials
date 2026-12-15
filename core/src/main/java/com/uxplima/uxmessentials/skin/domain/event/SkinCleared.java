package com.uxplima.uxmessentials.skin.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record SkinCleared(PlayerRef who, Instant at) implements SkinEvent {

    public SkinCleared {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(at, "at");
    }
}
