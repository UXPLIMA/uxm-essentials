package com.uxplima.uxmessentials.discord;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

public final class NotificationRateLimiter {

    private final int maxPerWindow;
    private final long windowMillis;
    private final LongSupplier clock;

    private final AtomicLong windowStart;
    private final AtomicLong count = new AtomicLong();

    public NotificationRateLimiter(int maxPerWindow, Duration window, LongSupplier clock) {
        if (maxPerWindow <= 0) {
            throw new IllegalArgumentException("maxPerWindow must be > 0");
        }
        this.maxPerWindow = maxPerWindow;
        this.windowMillis = Objects.requireNonNull(window, "window").toMillis();
        if (windowMillis <= 0) {
            throw new IllegalArgumentException("window must be positive");
        }
        this.clock = Objects.requireNonNull(clock, "clock");
        this.windowStart = new AtomicLong(clock.getAsLong());
    }

    public synchronized boolean tryAcquire() {
        long now = clock.getAsLong();
        if (now - windowStart.get() >= windowMillis) {
            windowStart.set(now);
            count.set(0L);
        }
        if (count.get() >= maxPerWindow) {
            return false;
        }
        count.incrementAndGet();
        return true;
    }
}
