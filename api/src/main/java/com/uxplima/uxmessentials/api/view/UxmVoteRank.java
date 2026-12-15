package com.uxplima.uxmessentials.api.view;

import java.util.Objects;
import java.util.UUID;

public record UxmVoteRank(int rank, UUID playerId, String playerName, long votes) {

    public UxmVoteRank {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(playerName, "playerName");
        if (rank < 1) {
            throw new IllegalArgumentException("rank counts from one: " + rank);
        }
        if (votes < 0L) {
            throw new IllegalArgumentException("votes must not be negative: " + votes);
        }
    }
}
