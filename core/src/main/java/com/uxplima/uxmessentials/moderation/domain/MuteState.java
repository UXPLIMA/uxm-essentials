package com.uxplima.uxmessentials.moderation.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public sealed interface MuteState permits MuteState.None, MuteState.Permanent, MuteState.Timed {

    static MuteState none() {
        return None.INSTANCE;
    }

    static MuteState permanent(Issuer issuer, Optional<String> reason, Instant issuedAt) {
        return new Permanent(issuer, reason, issuedAt, Optional.empty());
    }

    static MuteState permanent(
            Issuer issuer, Optional<String> reason, Instant issuedAt, Optional<DrawnReason> drawnReason) {
        return new Permanent(issuer, reason, issuedAt, drawnReason);
    }

    static MuteState timed(Instant until, Issuer issuer, Optional<String> reason, Instant issuedAt) {
        return new Timed(until, issuer, reason, issuedAt, Optional.empty());
    }

    static MuteState timed(
            Instant until,
            Issuer issuer,
            Optional<String> reason,
            Instant issuedAt,
            Optional<DrawnReason> drawnReason) {
        return new Timed(until, issuer, reason, issuedAt, drawnReason);
    }

    boolean isActiveAt(Instant now);

    Optional<Instant> expiry();

    record None() implements MuteState {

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

    record Permanent(Issuer issuer, Optional<String> reason, Instant issuedAt, Optional<DrawnReason> drawnReason)
            implements MuteState {

        public Permanent {
            Objects.requireNonNull(issuer, "issuer");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(issuedAt, "issuedAt");
            Objects.requireNonNull(drawnReason, "drawnReason");
        }

        public Permanent(Issuer issuer, Optional<String> reason, Instant issuedAt) {
            this(issuer, reason, issuedAt, Optional.empty());
        }

        @Override
        public boolean isActiveAt(Instant now) {
            Objects.requireNonNull(now, "now");
            return true;
        }

        @Override
        public Optional<Instant> expiry() {
            return Optional.empty();
        }
    }

    record Timed(
            Instant until, Issuer issuer, Optional<String> reason, Instant issuedAt, Optional<DrawnReason> drawnReason)
            implements MuteState {

        public Timed {
            Objects.requireNonNull(until, "until");
            Objects.requireNonNull(issuer, "issuer");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(issuedAt, "issuedAt");
            Objects.requireNonNull(drawnReason, "drawnReason");
        }

        public Timed(Instant until, Issuer issuer, Optional<String> reason, Instant issuedAt) {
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
