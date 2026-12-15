package com.uxplima.uxmessentials.moderation.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public record SanctionHistoryEntry(
        SanctionAction action,
        UUID target,
        Issuer actor,
        Optional<String> reason,
        Instant at,
        Optional<Instant> expiry,
        Optional<String> ip,
        Optional<DrawnReason> drawnReason) {

    public SanctionHistoryEntry {
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(at, "at");
        Objects.requireNonNull(expiry, "expiry");
        Objects.requireNonNull(ip, "ip");
        Objects.requireNonNull(drawnReason, "drawnReason");
    }

    public SanctionHistoryEntry(
            SanctionAction action,
            UUID target,
            Issuer actor,
            Optional<String> reason,
            Instant at,
            Optional<Instant> expiry,
            Optional<String> ip) {
        this(action, target, actor, reason, at, expiry, ip, Optional.empty());
    }
}
