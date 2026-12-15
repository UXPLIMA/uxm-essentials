package com.uxplima.uxmessentials.api.view;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record UxmSecurityStatus(
        UUID playerId, boolean totpEnabled, boolean pinSet, Optional<Instant> enrolledAt, boolean lockedOut) {

    public UxmSecurityStatus {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(enrolledAt, "enrolledAt");
    }

    public boolean enrolled() {
        return totpEnabled || pinSet;
    }
}
