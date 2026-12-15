package com.uxplima.uxmessentials.security.application;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.security.application.port.AttemptStore;
import com.uxplima.uxmessentials.security.domain.LockoutPolicy;

public final class AttemptLimiter {

    private final AttemptStore store;
    private final Consumer<UUID> revokeSession;
    private final LockoutPolicy policy;
    private final Duration lockout;

    private final ConcurrentHashMap<UUID, Instant> known = new ConcurrentHashMap<>();

    private final Set<UUID> checking = ConcurrentHashMap.newKeySet();

    static final int REFUNDS_PER_WINDOW = 3;

    private final ConcurrentHashMap<UUID, Refunds> refunds = new ConcurrentHashMap<>();

    public AttemptLimiter(AttemptStore store, Consumer<UUID> revokeSession, LockoutPolicy policy, Duration lockout) {
        this.store = Objects.requireNonNull(store, "store");
        this.revokeSession = Objects.requireNonNull(revokeSession, "revokeSession");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.lockout = Objects.requireNonNull(lockout, "lockout");
        if (lockout.isNegative()) {
            throw new IllegalArgumentException("lockout must not be negative: " + lockout);
        }
    }

    public boolean isLockedOut(UUID playerId, Instant now) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(now, "now");
        Optional<Instant> until = store.lockedUntil(playerId);
        if (until.isEmpty()) {
            known.remove(playerId);
            return false;
        }
        if (!now.isBefore(until.get())) {
            store.clearExpired(playerId, now);
            known.remove(playerId);
            return false;
        }
        known.put(playerId, until.get());
        return true;
    }

    public boolean knownLockedOut(UUID playerId, Instant now) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(now, "now");
        Instant until = known.get(playerId);
        return until != null && now.isBefore(until);
    }

    public Checked check(UUID playerId, Instant now, Proof proof) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(proof, "proof");
        if (!checking.add(playerId)) {
            return Checked.BUSY;
        }
        try {
            Attempt attempt = begin(playerId, now);
            if (attempt.refused()) {
                return attempt.lockedNow() ? Checked.LOCKED_NOW : Checked.ALREADY_LOCKED;
            }
            Comparison comparison;
            try {
                comparison = proof.read();
            } catch (RuntimeException failure) {
                giveBack(playerId, now, failure);
                throw failure;
            }
            boolean right;
            try {
                right = comparison.matches();
            } catch (RuntimeException failure) {
                right = false;
            }
            if (!right) {
                if (policy.evaluate(attempt.count()) == LockoutPolicy.AttemptOutcome.LOCKED_OUT) {
                    lock(playerId, now);
                    return Checked.LOCKED_NOW;
                }
                if (lockedNow(playerId, now)) {
                    return Checked.ALREADY_LOCKED;
                }
                return new Checked(Verdict.WRONG, policy.remaining(attempt.count()));
            }
            return succeeded(playerId, now) ? Checked.PASSED : Checked.ALREADY_LOCKED;
        } finally {
            checking.remove(playerId);
        }
    }

    private void giveBack(UUID playerId, Instant now, RuntimeException cause) {
        Refunds window = refunds.compute(
                playerId,
                (id, held) -> held == null || !now.isBefore(held.start().plus(lockout))
                        ? new Refunds(now, 1)
                        : new Refunds(held.start(), held.count() + 1));
        if (window.count() > REFUNDS_PER_WINDOW) {
            return;
        }
        try {
            store.refundFailure(playerId);
        } catch (RuntimeException refundFailed) {
            cause.addSuppressed(refundFailed);
        }
    }

    @FunctionalInterface
    public interface Proof {

        Comparison read();
    }

    @FunctionalInterface
    public interface Comparison {

        boolean matches();
    }

    private record Refunds(Instant start, int count) {}

    public Attempt begin(UUID playerId, Instant now) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(now, "now");
        if (isLockedOut(playerId, now)) {
            return Attempt.denied();
        }
        int count = store.addFailure(playerId);
        try {
            if (count > policy.maxAttempts()) {
                lock(playerId, now);
                return new Attempt(true, 0, true);
            }
            if (lockedNow(playerId, now)) {
                return Attempt.denied();
            }
        } catch (RuntimeException failure) {
            giveBack(playerId, now, failure);
            throw failure;
        }
        return new Attempt(false, count, false);
    }

    public boolean succeeded(UUID playerId, Instant now) {
        Objects.requireNonNull(playerId, "playerId");
        store.clearFailures(playerId);
        return !isLockedOut(playerId, now);
    }

    public Outcome failed(UUID playerId, Attempt attempt, Instant now) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(attempt, "attempt");
        Objects.requireNonNull(now, "now");
        if (attempt.refused() || policy.evaluate(attempt.count()) == LockoutPolicy.AttemptOutcome.LOCKED_OUT) {
            lock(playerId, now);
            return Outcome.locked();
        }
        if (lockedNow(playerId, now)) {
            return Outcome.locked();
        }
        return Outcome.retry(policy.remaining(attempt.count()));
    }

    public boolean clearLockout(UUID playerId, Instant now) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(now, "now");
        known.remove(playerId);
        return store.clear(playerId, now);
    }

    public void forgetKnown() {
        known.clear();
    }

    private boolean lockedNow(UUID playerId, Instant now) {
        Optional<Instant> until = store.lockedUntil(playerId);
        if (until.isPresent() && now.isBefore(until.get())) {
            known.put(playerId, until.get());
            return true;
        }
        return false;
    }

    private void lock(UUID playerId, Instant now) {
        Instant until = now.plus(lockout);
        store.lock(playerId, until);
        known.put(playerId, until);
        revokeSession.accept(playerId);
    }

    public record Attempt(boolean refused, int count, boolean lockedNow) {

        static Attempt denied() {
            return new Attempt(true, 0, false);
        }
    }

    public enum Verdict {
        PASSED,
        WRONG,
        LOCKED_NOW,
        ALREADY_LOCKED,
        BUSY
    }

    public record Checked(Verdict verdict, int remaining) {

        public static final Checked PASSED = new Checked(Verdict.PASSED, 0);
        public static final Checked LOCKED_NOW = new Checked(Verdict.LOCKED_NOW, 0);
        public static final Checked ALREADY_LOCKED = new Checked(Verdict.ALREADY_LOCKED, 0);
        public static final Checked BUSY = new Checked(Verdict.BUSY, 0);

        public Checked {
            Objects.requireNonNull(verdict, "verdict");
        }
    }

    public record Outcome(boolean lockedOut, int remaining) {

        static Outcome locked() {
            return new Outcome(true, 0);
        }

        static Outcome retry(int remaining) {
            return new Outcome(false, remaining);
        }
    }
}
