package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record RankChanged(String originServer, UUID player) implements NetworkMessage {

    public RankChanged {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(player, "player");
    }

    @Override
    public MessageType type() {
        return MessageType.RANK_CHANGED;
    }
}
