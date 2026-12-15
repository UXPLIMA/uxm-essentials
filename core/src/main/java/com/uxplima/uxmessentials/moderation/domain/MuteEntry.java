package com.uxplima.uxmessentials.moderation.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record MuteEntry(
        java.util.UUID target,
        Issuer issuer,
        Optional<String> reason,
        Optional<Instant> until,
        Optional<DrawnReason> drawnReason) {

    public MuteEntry {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(issuer, "issuer");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(until, "until");
        Objects.requireNonNull(drawnReason, "drawnReason");
    }

    public MuteEntry(java.util.UUID target, Issuer issuer, Optional<String> reason, Optional<Instant> until) {
        this(target, issuer, reason, until, Optional.empty());
    }
}
