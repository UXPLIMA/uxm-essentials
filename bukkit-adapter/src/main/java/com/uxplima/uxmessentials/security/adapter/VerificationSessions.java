package com.uxplima.uxmessentials.security.adapter;

import java.util.Map;
import java.util.Objects;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VerificationSessions {

    private final Map<UUID, Long> pending = new ConcurrentHashMap<>();

    private final AtomicLong tokens = new AtomicLong();

    public long begin(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        long token = tokens.incrementAndGet();
        pending.put(playerId, token);
        return token;
    }

    public boolean isPending(UUID playerId) {
        return pending.containsKey(Objects.requireNonNull(playerId, "playerId"));
    }

    public boolean isPending(UUID playerId, long token) {
        Long current = pending.get(Objects.requireNonNull(playerId, "playerId"));
        return current != null && current == token;
    }

    public OptionalLong token(UUID playerId) {
        Long current = pending.get(Objects.requireNonNull(playerId, "playerId"));
        return current == null ? OptionalLong.empty() : OptionalLong.of(current);
    }

    public void clear(UUID playerId) {
        pending.remove(Objects.requireNonNull(playerId, "playerId"));
    }

    public void clearAll() {
        pending.clear();
    }
}
