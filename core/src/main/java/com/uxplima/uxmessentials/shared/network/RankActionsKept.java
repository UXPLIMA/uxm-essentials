package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;
import java.util.UUID;

public record RankActionsKept(String originServer, UUID player) implements NetworkMessage {

    public RankActionsKept {
        Objects.requireNonNull(originServer, "originServer");
        Objects.requireNonNull(player, "player");
    }

    @Override
    public MessageType type() {
        return MessageType.RANK_ACTIONS_KEPT;
    }
}
