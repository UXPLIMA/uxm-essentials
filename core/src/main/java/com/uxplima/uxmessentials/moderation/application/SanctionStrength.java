package com.uxplima.uxmessentials.moderation.application;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.domain.TempbanState;

final class SanctionStrength {

    static final Optional<String> HELD = Optional.of("held_by_stronger");

    private SanctionStrength() {}

    static boolean outlasts(Optional<Instant> proposed, Optional<Instant> current) {
        Objects.requireNonNull(proposed, "proposed");
        Objects.requireNonNull(current, "current");
        if (current.isEmpty()) {
            return false;
        }
        return proposed.map(end -> end.isAfter(current.get())).orElse(true);
    }

    static Optional<Instant> endOf(TempbanState.Active ban) {
        Objects.requireNonNull(ban, "ban");
        return endOf(ban.issuedAt(), ban.until());
    }

    static Optional<Instant> endOf(Instant issuedAt, Instant until) {
        Objects.requireNonNull(issuedAt, "issuedAt");
        Objects.requireNonNull(until, "until");
        boolean permanent = !until.isBefore(issuedAt.plus(Ban.PERMANENT_SPAN));
        return permanent ? Optional.empty() : Optional.of(until);
    }
}
