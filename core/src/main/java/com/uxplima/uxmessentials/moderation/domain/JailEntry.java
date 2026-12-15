package com.uxplima.uxmessentials.moderation.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record JailEntry(
        java.util.UUID target,
        String jail,
        Issuer issuer,
        Optional<String> reason,
        Optional<Instant> until,
        Optional<Duration> remaining) {

    public JailEntry {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(jail, "jail");
        Objects.requireNonNull(issuer, "issuer");
        Objects.requireNonNull(reason, "reason");
        Objects.requireNonNull(until, "until");
        Objects.requireNonNull(remaining, "remaining");
    }
}
