package com.uxplima.uxmessentials.skin.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.skin.domain.SkinSource;

public record SkinChanged(PlayerRef who, SkinSource source, Instant at) implements SkinEvent {

    public SkinChanged {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(at, "at");
    }
}
