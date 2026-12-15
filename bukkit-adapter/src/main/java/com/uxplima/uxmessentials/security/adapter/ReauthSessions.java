package com.uxplima.uxmessentials.security.adapter;

import java.util.Objects;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ReauthSessions {

    private final ConcurrentHashMap<UUID, Prompt> pending = new ConcurrentHashMap<>();

    private final AtomicLong tokens = new AtomicLong();

    public long begin(UUID playerId, String commandLine) {
        long token = tokens.incrementAndGet();
        pending.put(
                Objects.requireNonNull(playerId, "playerId"),
                new Prompt(Objects.requireNonNull(commandLine, "commandLine"), token));
        return token;
    }

    public OptionalLong token(UUID playerId) {
        Prompt prompt = pending.get(Objects.requireNonNull(playerId, "playerId"));
        return prompt == null ? OptionalLong.empty() : OptionalLong.of(prompt.token());
    }

    public boolean isPending(UUID playerId, long token) {
        Prompt prompt = pending.get(Objects.requireNonNull(playerId, "playerId"));
        return prompt != null && prompt.token() == token;
    }

    public boolean isPending(UUID playerId) {
        return pending.containsKey(Objects.requireNonNull(playerId, "playerId"));
    }

    public @Nullable String pendingCommand(UUID playerId) {
        Prompt prompt = pending.get(Objects.requireNonNull(playerId, "playerId"));
        return prompt == null ? null : prompt.commandLine();
    }

    public void clear(UUID playerId) {
        pending.remove(Objects.requireNonNull(playerId, "playerId"));
    }

    public void clearAll() {
        pending.clear();
    }

    private record Prompt(String commandLine, long token) {}
}
