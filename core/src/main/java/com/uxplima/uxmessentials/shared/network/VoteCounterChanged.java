package com.uxplima.uxmessentials.shared.network;

import java.util.Objects;

public record VoteCounterChanged(String originServer) implements NetworkMessage {

    public VoteCounterChanged {
        Objects.requireNonNull(originServer, "originServer");
        if (originServer.isBlank()) {
            throw new IllegalArgumentException("originServer must not be blank");
        }
    }

    @Override
    public MessageType type() {
        return MessageType.VOTE_COUNTER_CHANGED;
    }
}
