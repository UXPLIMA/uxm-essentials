package com.uxplima.uxmessentials.playerstate.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.domain.SpeedValue;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record SpeedChanged(PlayerRef subject, PlayerRef actor, Kind kind, SpeedValue value, Instant at)
        implements PlayerStateEvent {

    public SpeedChanged {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(at, "at");
    }

    public enum Kind {
        WALK,
        FLY
    }
}
