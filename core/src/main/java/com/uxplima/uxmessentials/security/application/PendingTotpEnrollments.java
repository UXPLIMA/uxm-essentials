package com.uxplima.uxmessentials.security.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.security.domain.TwoFactorSecret;

public final class PendingTotpEnrollments {

    private final ConcurrentHashMap<UUID, TwoFactorSecret> pending = new ConcurrentHashMap<>();

    public void store(UUID playerId, TwoFactorSecret secret) {
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(secret, "secret");
        pending.put(playerId, secret);
    }

    public Optional<TwoFactorSecret> pending(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return Optional.ofNullable(pending.get(playerId));
    }

    public void clear(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        pending.remove(playerId);
    }

    public void clearAll() {
        pending.clear();
    }
}
