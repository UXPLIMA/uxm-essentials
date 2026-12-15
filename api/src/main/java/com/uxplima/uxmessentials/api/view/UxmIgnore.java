package com.uxplima.uxmessentials.api.view;

import java.util.Objects;
import java.util.UUID;

public record UxmIgnore(UUID playerId, UxmIgnoreScope scope) {

    public UxmIgnore {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(scope, "scope");
    }
}
