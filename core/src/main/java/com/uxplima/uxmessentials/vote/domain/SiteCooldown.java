package com.uxplima.uxmessentials.vote.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record SiteCooldown(String site, Optional<Instant> lastVoteAt, Duration cooldown) {

    public SiteCooldown {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(lastVoteAt, "lastVoteAt");
        Objects.requireNonNull(cooldown, "cooldown");
    }

    public boolean isVotable(Instant now) {
        Objects.requireNonNull(now, "now");
        if (lastVoteAt.isEmpty()) {
            return true;
        }
        Instant availableAt = lastVoteAt.get().plus(cooldown);
        return !now.isBefore(availableAt);
    }

    public Duration remaining(Instant now) {
        Objects.requireNonNull(now, "now");
        if (isVotable(now)) {
            return Duration.ZERO;
        }
        Instant availableAt = lastVoteAt.get().plus(cooldown);
        return Duration.between(now, availableAt);
    }
}
