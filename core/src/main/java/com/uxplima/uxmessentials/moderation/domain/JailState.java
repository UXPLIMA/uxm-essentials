package com.uxplima.uxmessentials.moderation.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public sealed interface JailState permits JailState.None, JailState.Active {

    static JailState none() {
        return None.INSTANCE;
    }

    static JailState permanent(String jail, Issuer issuer, Optional<String> reason, Instant issuedAt) {
        return new Active(jail, Optional.empty(), Optional.empty(), issuer, reason, issuedAt);
    }

    static JailState onlineTimed(
            String jail, Duration remaining, Issuer issuer, Optional<String> reason, Instant issuedAt) {
        Objects.requireNonNull(remaining, "remaining");
        return new Active(jail, Optional.of(remaining), Optional.empty(), issuer, reason, issuedAt);
    }

    static JailState wallClockTimed(
            String jail, Instant until, Issuer issuer, Optional<String> reason, Instant issuedAt) {
        Objects.requireNonNull(until, "until");
        return new Active(jail, Optional.empty(), Optional.of(until), issuer, reason, issuedAt);
    }

    boolean isActiveAt(Instant now);

    record None() implements JailState {

        private static final None INSTANCE = new None();

        @Override
        public boolean isActiveAt(Instant now) {
            return false;
        }
    }

    record Active(
            String jail,
            Optional<Duration> remaining,
            Optional<Instant> until,
            Issuer issuer,
            Optional<String> reason,
            Instant issuedAt)
            implements JailState {

        public Active {
            Objects.requireNonNull(jail, "jail");
            Objects.requireNonNull(remaining, "remaining");
            Objects.requireNonNull(until, "until");
            Objects.requireNonNull(issuer, "issuer");
            Objects.requireNonNull(reason, "reason");
            Objects.requireNonNull(issuedAt, "issuedAt");
            if (jail.isBlank()) {
                throw new IllegalArgumentException("jail name must not be blank");
            }
            if (remaining.isPresent() && until.isPresent()) {
                throw new IllegalArgumentException("a jail is online-only or wall-clock timed, never both");
            }
            if (remaining.isPresent() && remaining.get().isNegative()) {
                throw new IllegalArgumentException("remaining online time must not be negative");
            }
        }

        public boolean isPermanent() {
            return remaining.isEmpty() && until.isEmpty();
        }

        public boolean isOnlineTimed() {
            return remaining.isPresent();
        }

        @Override
        public boolean isActiveAt(Instant now) {
            Objects.requireNonNull(now, "now");
            if (until.isPresent()) {
                return now.isBefore(until.get());
            }
            return remaining.map(left -> !left.isZero() && !left.isNegative()).orElse(true);
        }

        public Active tickOnline(Duration elapsedOnline) {
            Objects.requireNonNull(elapsedOnline, "elapsedOnline");
            if (remaining.isEmpty()) {
                return this;
            }
            Duration left = remaining.get().minus(elapsedOnline);
            Duration clamped = left.isNegative() ? Duration.ZERO : left;
            return new Active(jail, Optional.of(clamped), until, issuer, reason, issuedAt);
        }

        public boolean isServed() {
            return remaining.map(left -> left.isZero() || left.isNegative()).orElse(false);
        }
    }
}
