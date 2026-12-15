package com.uxplima.uxmessentials.moderation.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public sealed interface TempbanState permits TempbanState.None, TempbanState.Active {

    static TempbanState none() {
        return None.INSTANCE;
    }

    static TempbanState active(Instant until, Issuer issuer, Optional<String> reason, Instant issuedAt) {
        return new Active(until, issuer, reason, issuedAt, Optional.empty());
    }

    static TempbanState active(
            Instant until,
            Issuer issuer,
            Optional<String> reason,
            Instant issuedAt,
            Optional<DrawnReason> drawnReason) {
        return new Active(until, issuer, reason, issuedAt, drawnReason);
    }

    boolean isActiveAt(Instant now);

    Optional<Instant> expiry();

    record None() implements TempbanState {

        private static final None INSTANCE = new None();

        @Override
        public boolean isActiveAt(Instant now) {
            return false;
        }

        @Override
        public Optional<Instant> expiry() {
            return Optional.empty();
        }
    }

    record Active(
            Instant until, Issuer issuer, Optional<String> reason, Instant issuedAt, Optional<DrawnReason> drawnReason)
            implements TempbanState {

        public Active {
            Objects.requireNonNull(until, "until");
            Objects.requireNonNull(issuer, "issuer");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(issuedAt, "issuedAt");
            Objects.requireNonNull(drawnReason, "drawnReason");
        }

        public Active(Instant until, Issuer issuer, Optional<String> reason, Instant issuedAt) {
            this(until, issuer, reason, issuedAt, Optional.empty());
        }

        @Override
        public boolean isActiveAt(Instant now) {
            Objects.requireNonNull(now, "now");
            return now.isBefore(until);
        }

        @Override
        public Optional<Instant> expiry() {
            return Optional.of(until);
        }
    }
}
