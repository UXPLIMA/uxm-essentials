package com.uxplima.uxmessentials.rest.auth;

import java.time.Clock;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

public final class RateLimiter {

    private final int perMinute;
    private final Clock clock;
    private final ConcurrentMap<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimiter(int perMinute, Clock clock) {
        if (perMinute < 1) {
            throw new IllegalArgumentException("the limit must be at least one a minute: " + perMinute);
        }
        this.perMinute = perMinute;
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public boolean allow(String label) {
        long minute = clock.millis() / 60_000L;
        Window window = windows.compute(
                Objects.requireNonNull(label, "label"),
                (name, current) -> current == null || current.minute != minute ? new Window(minute) : current);
        return window.used.incrementAndGet() <= perMinute;
    }

    public long secondsUntilReset() {
        return 60L - (clock.millis() / 1000L) % 60L;
    }

    private static final class Window {

        private final long minute;
        private final AtomicInteger used = new AtomicInteger();

        private Window(long minute) {
            this.minute = minute;
        }
    }
}
