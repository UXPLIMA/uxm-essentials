package com.uxplima.uxmessentials.playerstate.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.domain.GameModeRef;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record GameModeChanged(PlayerRef subject, PlayerRef actor, GameModeRef mode, Instant at)
        implements PlayerStateEvent {

    public GameModeChanged {
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(at, "at");
    }
}
