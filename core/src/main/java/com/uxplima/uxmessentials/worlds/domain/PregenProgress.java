package com.uxplima.uxmessentials.worlds.domain;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

public record PregenProgress(long done, long total, Duration elapsed) {

    public PregenProgress {
        Objects.requireNonNull(elapsed, "elapsed");
        if (done < 0) {
            throw new IllegalArgumentException("done must not be negative: " + done);
        }
        if (total < 0) {
            throw new IllegalArgumentException("total must not be negative: " + total);
        }
    }

    public double fraction() {
        return total <= 0 ? 1.0 : Math.min(1.0, (double) done / total);
    }

    public Optional<Duration> eta() {
        if (done <= 0 || done >= total) {
            return Optional.empty();
        }
        long remaining = total - done;
        return Optional.of(elapsed.dividedBy(done).multipliedBy(remaining));
    }
}
