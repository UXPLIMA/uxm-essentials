package com.uxplima.uxmessentials.worlds.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record PendingDeletion(WorldName name, UUID requester, Instant stagedAt) {
    public PendingDeletion {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(requester, "requester");
        Objects.requireNonNull(stagedAt, "stagedAt");
    }

    public boolean expiredAt(Instant now, Duration timeout) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(timeout, "timeout");
        return Duration.between(stagedAt, now).compareTo(timeout) > 0;
    }
}
