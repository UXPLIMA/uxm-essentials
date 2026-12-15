package com.uxplima.uxmessentials.moderation.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record BanEntry(
        java.util.UUID target,
        Issuer issuer,
        Optional<String> reason,
        Instant until,
        Instant issuedAt,
        Optional<DrawnReason> drawnReason) {

    public BanEntry {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(issuer, "issuer");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(until, "until");
        Objects.requireNonNull(issuedAt, "issuedAt");
        Objects.requireNonNull(drawnReason, "drawnReason");
    }

    public BanEntry(java.util.UUID target, Issuer issuer, Optional<String> reason, Instant until, Instant issuedAt) {
        this(target, issuer, reason, until, issuedAt, Optional.empty());
    }
}
