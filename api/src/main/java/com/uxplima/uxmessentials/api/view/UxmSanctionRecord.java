package com.uxplima.uxmessentials.api.view;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record UxmSanctionRecord(
        UxmSanctionAction action,
        UUID playerId,
        UxmIssuer actor,
        Optional<String> reason,
        Instant at,
        Optional<Instant> expiry) {

    public UxmSanctionRecord {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(expiry, "expiry");
    }
}
