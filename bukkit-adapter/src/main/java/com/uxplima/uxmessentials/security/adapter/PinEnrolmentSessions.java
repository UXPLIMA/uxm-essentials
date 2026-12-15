package com.uxplima.uxmessentials.security.adapter;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PinEnrolmentSessions {

    private static final String NONE = "";

    private final Map<UUID, String> entries = new ConcurrentHashMap<>();

    private final Map<UUID, Long> tokens = new ConcurrentHashMap<>();

    private final AtomicLong nextToken = new AtomicLong();

    public void begin(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        tokens.put(playerId, nextToken.incrementAndGet());
        entries.put(playerId, NONE);
    }

    public OptionalLong token(UUID playerId) {
        Long token = tokens.get(Objects.requireNonNull(playerId, "playerId"));
        return token == null || !entries.containsKey(playerId) ? OptionalLong.empty() : OptionalLong.of(token);
    }

    public boolean isPending(UUID playerId, long token) {
        Long current = tokens.get(Objects.requireNonNull(playerId, "playerId"));
        return current != null && current == token && entries.containsKey(playerId);
    }

    public boolean isPending(UUID playerId) {
        return entries.containsKey(Objects.requireNonNull(playerId, "playerId"));
    }

    public Optional<String> firstEntry(UUID playerId) {
        String entry = entries.get(Objects.requireNonNull(playerId, "playerId"));
        return entry == null || entry.equals(NONE) ? Optional.empty() : Optional.of(entry);
    }

    public void rememberFirst(UUID playerId, String pin) {
        Objects.requireNonNull(pin, "pin");
        entries.computeIfPresent(Objects.requireNonNull(playerId, "playerId"), (id, previous) -> pin);
    }

    public void restart(UUID playerId) {
        entries.computeIfPresent(Objects.requireNonNull(playerId, "playerId"), (id, previous) -> NONE);
    }

    public void clear(UUID playerId) {
        entries.remove(Objects.requireNonNull(playerId, "playerId"));
        tokens.remove(playerId);
    }

    public void clearAll() {
        entries.clear();
        tokens.clear();
    }
}
