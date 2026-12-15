package com.uxplima.uxmessentials.api.view;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record UxmPlayerState(
        UUID playerId,
        boolean godMode,
        boolean flying,
        Optional<UxmGameMode> gameMode,
        float walkSpeed,
        float flySpeed) {

    public UxmPlayerState {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(gameMode, "gameMode");
    }
}
