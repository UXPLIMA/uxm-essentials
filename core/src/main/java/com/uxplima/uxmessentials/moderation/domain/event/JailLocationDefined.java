package com.uxplima.uxmessentials.moderation.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record JailLocationDefined(String jail, PlayerRef definedBy, Instant at) implements ModerationEvent {

    public JailLocationDefined {
        Objects.requireNonNull(jail, "jail");
        Objects.requireNonNull(definedBy, "definedBy");
        Objects.requireNonNull(at, "at");
    }
}
