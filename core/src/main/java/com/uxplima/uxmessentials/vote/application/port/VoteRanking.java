package com.uxplima.uxmessentials.vote.application.port;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record VoteRanking(PlayerRef player, long votes) {

    public VoteRanking {
        Objects.requireNonNull(player, "player");
        if (votes < 0) {
            throw new IllegalArgumentException("votes must not be negative: " + votes);
        }
    }
}
