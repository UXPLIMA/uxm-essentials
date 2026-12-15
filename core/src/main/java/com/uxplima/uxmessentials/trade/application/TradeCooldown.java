package com.uxplima.uxmessentials.trade.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TradeCooldown {

    private final Clock clock;
    private final Duration window;
    private final ConcurrentHashMap<UUID, Instant> lastRequest = new ConcurrentHashMap<>();

    public TradeCooldown(Clock clock, Duration window) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.window = Objects.requireNonNull(window, "window");
        if (window.isNegative()) {
            throw new IllegalArgumentException("cooldown window must not be negative: " + window);
        }
    }

    public long remainingSeconds(UUID player) {
        Objects.requireNonNull(player, "player");
        if (window.isZero()) {
            return 0;
        }
        Instant last = lastRequest.get(player);
        if (last == null) {
            return 0;
        }
        long remainingMillis =
                window.toMillis() - Duration.between(last, clock.instant()).toMillis();
        return remainingMillis <= 0 ? 0 : (remainingMillis + 999) / 1000;
    }

    public Instant stamp(UUID player) {
        Objects.requireNonNull(player, "player");
        Instant now = clock.instant();
        lastRequest.put(player, now);
        return now;
    }

    public void release(UUID player, Instant stampedAt) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(stampedAt, "stampedAt");
        lastRequest.remove(player, stampedAt);
    }

    public void forget(UUID player) {
        Objects.requireNonNull(player, "player");
        lastRequest.remove(player);
    }
}
