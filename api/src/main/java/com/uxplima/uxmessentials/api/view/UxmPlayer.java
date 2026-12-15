package com.uxplima.uxmessentials.api.view;

import java.util.Objects;
import java.util.UUID;

public record UxmPlayer(UUID playerId, String name) {

    public UxmPlayer {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(name, "name");
    }
}
