package com.uxplima.uxmessentials.vote.application;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.vote.domain.BroadcastType;

public final class BroadcastDecision {

    private BroadcastDecision() {}

    public static boolean shouldBroadcast(
            BroadcastType type,
            boolean voterOnline,
            long dailyAfter,
            boolean blacklisted,
            Optional<Instant> lastBroadcast,
            Instant now,
            Duration cooldown) {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(lastBroadcast, "lastBroadcast");
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(cooldown, "cooldown");
        if (blacklisted) {
            return false;
        }
        return switch (type) {
            case NONE -> false;
            case EVERY_VOTE -> true;
            case ONLINE_ONLY -> voterOnline;
            case FIRST_VOTE_OF_DAY -> dailyAfter == 1;
            case COOLDOWN_PER_PLAYER ->
                voterOnline
                        && (lastBroadcast.isEmpty()
                                || !now.isBefore(lastBroadcast.get().plus(cooldown)));
        };
    }
}
