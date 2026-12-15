package com.uxplima.uxmessentials.api.view;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record UxmPresence(UUID playerId, boolean afk, Optional<String> afkReason, Instant lastActivity) {

    public UxmPresence {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(afkReason, "afkReason");
        Objects.requireNonNull(lastActivity, "lastActivity");
    }
}
