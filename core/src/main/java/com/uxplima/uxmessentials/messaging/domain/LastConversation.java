package com.uxplima.uxmessentials.messaging.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record LastConversation(PlayerRef partner, Instant lastTouched) {

    public LastConversation {
        Objects.requireNonNull(partner, "partner");
        Objects.requireNonNull(lastTouched, "lastTouched");
    }

    public static LastConversation with(PlayerRef partner, Instant at) {
        return new LastConversation(partner, at);
    }

    public LastConversation touchedAt(Instant at) {
        return new LastConversation(partner, Objects.requireNonNull(at, "at"));
    }

    public boolean isFresh(Instant now, Duration ttl) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(ttl, "ttl");
        if (ttl.isZero() || ttl.isNegative()) {
            return true;
        }
        return !now.isAfter(lastTouched.plus(ttl));
    }
}
