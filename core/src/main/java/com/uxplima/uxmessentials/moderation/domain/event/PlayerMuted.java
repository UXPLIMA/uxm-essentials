package com.uxplima.uxmessentials.moderation.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record PlayerMuted(PlayerRef target, MuteState mute, Instant at) implements ModerationEvent {

    public PlayerMuted {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(mute, "mute");
        Objects.requireNonNull(at, "at");
    }
}
