package com.uxplima.uxmessentials.api.view;

import java.util.Objects;
import java.util.UUID;

public record UxmBaltopEntry(int rank, UUID playerId, String playerName, UxmMoney balance) {

    public UxmBaltopEntry {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(playerName, "playerName");
        Objects.requireNonNull(balance, "balance");
        if (rank < 1) {
            throw new IllegalArgumentException("leaderboard rank counts from one: " + rank);
        }
    }
}
