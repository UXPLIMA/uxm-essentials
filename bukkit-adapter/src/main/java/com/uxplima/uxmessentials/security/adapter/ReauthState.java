package com.uxplima.uxmessentials.security.adapter;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ReauthState {

    private final ConcurrentHashMap<UUID, Instant> lastVerified = new ConcurrentHashMap<>();

    public void stamp(UUID playerId, Instant when) {
        lastVerified.put(Objects.requireNonNull(playerId, "playerId"), Objects.requireNonNull(when, "when"));
    }

    public @Nullable Instant lastVerified(UUID playerId) {
        return lastVerified.get(Objects.requireNonNull(playerId, "playerId"));
    }

    public void clear(UUID playerId) {
        lastVerified.remove(Objects.requireNonNull(playerId, "playerId"));
    }

    public void clearAll() {
        lastVerified.clear();
    }
}
