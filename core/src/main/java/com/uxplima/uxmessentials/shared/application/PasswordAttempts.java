package com.uxplima.uxmessentials.shared.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import org.jspecify.annotations.Nullable;

public final class PasswordAttempts {

    public static final int DEFAULT_MAX_ATTEMPTS = 3;

    public static final Duration DEFAULT_LOCKOUT = Duration.ofSeconds(60);

    private static final int SWEEP_ABOVE = 1024;

    private final int maxAttempts;
    private final Duration lockout;
    private final Clock clock;
    private final ConcurrentHashMap<Key, Count> counts = new ConcurrentHashMap<>();

    public PasswordAttempts(int maxAttempts, Duration lockout, Clock clock) {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("at least one password attempt must be allowed: " + maxAttempts);
        }
        Objects.requireNonNull(lockout, "lockout");
        if (lockout.isNegative()) {
            throw new IllegalArgumentException("the password lockout must not be negative: " + lockout);
        }
        this.maxAttempts = maxAttempts;
        this.lockout = lockout;
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public static PasswordAttempts fromConfig(ConfigStore config, Clock clock) {
        Objects.requireNonNull(config, "config");
        int maxAttempts = Math.max(1, config.getInt("password-attempts.max-attempts", DEFAULT_MAX_ATTEMPTS));
        long lockoutSeconds =
                Math.max(0L, config.getLong("password-attempts.lockout-seconds", DEFAULT_LOCKOUT.toSeconds()));
        return new PasswordAttempts(maxAttempts, Duration.ofSeconds(lockoutSeconds), clock);
    }

    public static PasswordAttempts defaults(Clock clock) {
        return new PasswordAttempts(DEFAULT_MAX_ATTEMPTS, DEFAULT_LOCKOUT, clock);
    }

    public Optional<Duration> reserve(UUID player, String warpKey) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(warpKey, "warpKey");
        if (lockout.isZero()) {
            return Optional.empty();
        }
        Instant now = clock.instant();
        sweepIfLarge(now);
        AtomicReference<@Nullable Duration> locked = new AtomicReference<>();
        counts.compute(new Key(player, warpKey), (key, count) -> {
            @Nullable Instant until = count == null ? null : count.lockedUntil();
            if (count != null && until != null && now.isBefore(until)) {
                locked.set(Duration.between(now, until));
                return count;
            }
            Count running = count == null || count.endedBy(now, lockout) ? new Count(0, now, null) : count;
            int tries = running.tries() + 1;
            return new Count(tries, running.since(), tries >= maxAttempts ? now.plus(lockout) : null);
        });
        return Optional.ofNullable(locked.get());
    }

    public void succeeded(UUID player, String warpKey) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(warpKey, "warpKey");
        counts.remove(new Key(player, warpKey));
    }

    private void sweepIfLarge(Instant now) {
        if (counts.size() > SWEEP_ABOVE) {
            counts.values().removeIf(count -> count.endedBy(now, lockout));
        }
    }

    private record Key(UUID player, String warp) {}

    private record Count(int tries, Instant since, @Nullable Instant lockedUntil) {

        boolean endedBy(Instant now, Duration window) {
            @Nullable Instant until = lockedUntil;
            if (until != null) {
                return !now.isBefore(until);
            }
            return !now.isBefore(since.plus(window));
        }
    }
}
