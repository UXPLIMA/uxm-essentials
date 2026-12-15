package com.uxplima.uxmessentials.bossbar.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record BossBarWindow(Optional<Instant> start, Instant end) {

    public BossBarWindow {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (start.isPresent() && !end.isAfter(start.get())) {
            throw new IllegalArgumentException("a boss bar window must end after it starts");
        }
    }

    public boolean activeAt(Instant now) {
        Objects.requireNonNull(now, "now");
        return start.map(begin -> !now.isBefore(begin)).orElse(true) && now.isBefore(end);
    }

    public Duration remaining(Instant now) {
        Objects.requireNonNull(now, "now");
        Duration left = Duration.between(now, end);
        return left.isNegative() ? Duration.ZERO : left;
    }

    public double fractionLeft(Instant now) {
        Objects.requireNonNull(now, "now");
        if (start.isEmpty()) {
            return now.isBefore(end) ? 1.0 : 0.0;
        }
        long total = Duration.between(start.get(), end).toMillis();
        double left = (double) remaining(now).toMillis() / total;
        return Math.max(0.0, Math.min(1.0, left));
    }
}
