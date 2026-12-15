package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PresenceTraits;

public record PresenceChanged(
        String originServer,
        long session,
        long sequence,
        UUID player,
        String playerName,
        boolean online,
        PresenceTraits traits)
        implements NetworkMessage {

    public PresenceChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(playerName, "playerName");
        Objects.requireNonNull(traits, "traits");
    }

    @Override
    public MessageType type() {
        return MessageType.PRESENCE_CHANGED;
    }
}
