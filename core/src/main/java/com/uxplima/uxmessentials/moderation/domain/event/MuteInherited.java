package com.uxplima.uxmessentials.moderation.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record MuteInherited(PlayerRef target, PlayerRef from, MuteState mute, Instant at) implements ModerationEvent {

    public MuteInherited {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(mute, "mute");
        Objects.requireNonNull(at, "at");
    }
}
