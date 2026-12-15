package com.uxplima.uxmessentials.playerwarps.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record RentState(Instant paidUntil, Optional<Instant> suspendedAt, Optional<Instant> archiveAfter) {

    public RentState {
        Objects.requireNonNull(paidUntil, "paidUntil");
        Objects.requireNonNull(suspendedAt, "suspendedAt");
        Objects.requireNonNull(archiveAfter, "archiveAfter");
    }

    public boolean isPaidThrough(Instant now) {
        Objects.requireNonNull(now, "now");
        return !now.isAfter(paidUntil);
    }

    public boolean isSuspended() {
        return suspendedAt.isPresent();
    }
}
