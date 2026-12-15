package com.uxplima.uxmessentials.playerwarps.domain;

import java.time.Instant;
import java.util.Objects;

public record Sponsorship(Instant activeUntil, int slot) {

    public Sponsorship {
        Objects.requireNonNull(activeUntil, "activeUntil");
        if (slot < 0) {
            throw new IllegalArgumentException("sponsorship slot must not be negative: " + slot);
        }
    }

    public boolean isActiveAt(Instant now) {
        Objects.requireNonNull(now, "now");
        return now.isBefore(activeUntil);
    }
}
