package com.uxplima.uxmessentials.security.adapter;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.security.application.AttemptLimiter;
import com.uxplima.uxmessentials.security.application.VerifyResult;
import com.uxplima.uxmessentials.security.application.VerifyTwoFactor;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class ProofChecks {

    private final Prover verify;
    private final AttemptLimiter limiter;
    private final Logger log;
    private final Clock clock;

    ProofChecks(VerifyTwoFactor verify, AttemptLimiter limiter, Logger log, Clock clock) {
        this(
                player -> {
                    VerifyTwoFactor.Prepared prepared = verify.prepare(player);
                    return prepared::verify;
                },
                limiter,
                log,
                clock);
    }

    ProofChecks(Prover verify, AttemptLimiter limiter, Logger log, Clock clock) {
        this.verify = Objects.requireNonNull(verify, "verify");
        this.limiter = Objects.requireNonNull(limiter, "limiter");
        this.log = Objects.requireNonNull(log, "log");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    Checked check(UUID player, String candidate) {
        Instant now = clock.instant();
        VerifyResult[] shown = {VerifyResult.INVALID};
        AttemptLimiter.Checked checked;
        try {
            checked = limiter.check(player, now, () -> {
                Prover.Check check = verify.prepare(player);
                return () -> {
                    try {
                        VerifyResult result = check.verify(candidate, now);
                        shown[0] = result;
                        return result != VerifyResult.INVALID;
                    } catch (RuntimeException failure) {
                        log.error("event=security_proof_unrecorded player=" + player, failure);
                        throw failure;
                    }
                };
            });
        } catch (RuntimeException failure) {
            log.error("event=security_proof_unchecked player=" + player, failure);
            return Checked.UNAVAILABLE;
        }
        return switch (checked.verdict()) {
            case PASSED -> new Checked(Status.PASSED, shown[0], 0);
            case WRONG -> new Checked(Status.WRONG, VerifyResult.INVALID, checked.remaining());
            case LOCKED_NOW -> Checked.LOCKED_NOW;
            case ALREADY_LOCKED -> Checked.ALREADY_LOCKED;
            case BUSY -> Checked.BUSY;
        };
    }

    @FunctionalInterface
    interface Prover {

        Check prepare(UUID player);

        @FunctionalInterface
        interface Check {

            VerifyResult verify(String candidate, Instant now);
        }
    }

    enum Status {
        PASSED,
        WRONG,
        LOCKED_NOW,
        ALREADY_LOCKED,
        BUSY,
        UNAVAILABLE
    }

    record Checked(Status status, VerifyResult result, int remaining) {

        static final Checked LOCKED_NOW = new Checked(Status.LOCKED_NOW, VerifyResult.INVALID, 0);
        static final Checked ALREADY_LOCKED = new Checked(Status.ALREADY_LOCKED, VerifyResult.INVALID, 0);
        static final Checked BUSY = new Checked(Status.BUSY, VerifyResult.INVALID, 0);
        static final Checked UNAVAILABLE = new Checked(Status.UNAVAILABLE, VerifyResult.INVALID, 0);

        Checked {
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(result, "result");
        }
    }
}
