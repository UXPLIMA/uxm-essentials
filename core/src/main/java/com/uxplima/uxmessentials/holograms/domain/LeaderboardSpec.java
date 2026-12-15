package com.uxplima.uxmessentials.holograms.domain;

import java.util.Locale;
import java.util.Objects;

public record LeaderboardSpec(String providerId, int limit) {

    public static final int MAX_LIMIT = 50;

    public LeaderboardSpec {
        Objects.requireNonNull(providerId, "providerId");
        providerId = providerId.strip().toLowerCase(Locale.ROOT);
        if (providerId.isEmpty()) {
            throw new IllegalArgumentException("leaderboard providerId must not be blank");
        }
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new IllegalArgumentException("leaderboard limit out of range [1, " + MAX_LIMIT + "]: " + limit);
        }
    }
}
