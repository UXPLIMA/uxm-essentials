package com.uxplima.uxmessentials.homes.domain.event;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record HomeLimitReached(PlayerRef owner, int currentCount, int limit) implements HomeEvent {

    public HomeLimitReached {
        Objects.requireNonNull(owner, "owner");
        if (currentCount < 0) {
            throw new IllegalArgumentException("currentCount must not be negative: " + currentCount);
        }
        if (limit < 0) {
            throw new IllegalArgumentException("limit must not be negative: " + limit);
        }
    }
}
