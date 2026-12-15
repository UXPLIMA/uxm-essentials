package com.uxplima.uxmessentials.trade.application;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record PendingTradeRequest(PlayerRef requester, PlayerRef target, Instant createdAt) {

    public PendingTradeRequest {
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(createdAt, "createdAt");
        if (requester.equals(target)) {
            throw new IllegalArgumentException("a player cannot send a trade request to themselves");
        }
    }
}
