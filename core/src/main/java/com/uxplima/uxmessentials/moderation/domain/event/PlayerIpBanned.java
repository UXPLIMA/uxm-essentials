package com.uxplima.uxmessentials.moderation.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.moderation.domain.IpBan;

public record PlayerIpBanned(IpBan ban) implements ModerationEvent {

    public PlayerIpBanned {
        Objects.requireNonNull(ban, "ban");
    }
}
