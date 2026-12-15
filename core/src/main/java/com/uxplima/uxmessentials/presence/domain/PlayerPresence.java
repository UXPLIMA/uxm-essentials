package com.uxplima.uxmessentials.presence.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record PlayerPresence(boolean afk, Optional<String> afkReason, Instant lastActivity, boolean vanished) {

    public PlayerPresence {
        Objects.requireNonNull(afkReason, "afkReason");
        Objects.requireNonNull(lastActivity, "lastActivity");
    }

    public static PlayerPresence active(Instant now) {
        return new PlayerPresence(false, Optional.empty(), Objects.requireNonNull(now, "now"), false);
    }

    public PlayerPresence cleared(Instant now) {
        Objects.requireNonNull(now, "now");
        return new PlayerPresence(false, Optional.empty(), now, vanished);
    }

    public PlayerPresence touched(Instant now) {
        Objects.requireNonNull(now, "now");
        return new PlayerPresence(afk, afkReason, now, vanished);
    }

    public PlayerPresence markAfk(Optional<String> reason) {
        Objects.requireNonNull(reason, "reason");
        return new PlayerPresence(true, reason, lastActivity, vanished);
    }

    public PlayerPresence vanish() {
        return new PlayerPresence(afk, afkReason, lastActivity, true);
    }

    public PlayerPresence unvanish() {
        return new PlayerPresence(afk, afkReason, lastActivity, false);
    }

    public boolean isIdlePast(Instant now, Duration threshold) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(threshold, "threshold");
        if (afk || threshold.isZero() || threshold.isNegative()) {
            return false;
        }
        return now.isAfter(lastActivity.plus(threshold));
    }
}
