package com.uxplima.uxmessentials.messaging.domain;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class IgnoreList {

    private final PlayerRef owner;
    private final Map<UUID, IgnoreEntry> entries;

    private IgnoreList(PlayerRef owner, Map<UUID, IgnoreEntry> entries) {
        this.owner = owner;
        this.entries = entries;
    }

    public static IgnoreList empty(PlayerRef owner) {
        return new IgnoreList(Objects.requireNonNull(owner, "owner"), new LinkedHashMap<>());
    }

    public static IgnoreList of(PlayerRef owner, List<IgnoreEntry> stored) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(stored, "stored");
        Map<UUID, IgnoreEntry> map = new LinkedHashMap<>();
        for (IgnoreEntry entry : stored) {
            map.put(entry.ignored().uuid(), entry);
        }
        return new IgnoreList(owner, map);
    }

    public PlayerRef owner() {
        return owner;
    }

    public IgnoreList ignore(PlayerRef ignored, IgnoreScope scope) {
        Objects.requireNonNull(ignored, "ignored");
        Objects.requireNonNull(scope, "scope");
        Map<UUID, IgnoreEntry> next = new LinkedHashMap<>(entries);
        next.put(ignored.uuid(), new IgnoreEntry(ignored, scope));
        return new IgnoreList(owner, next);
    }

    public IgnoreList unignore(PlayerRef ignored) {
        Objects.requireNonNull(ignored, "ignored");
        if (!entries.containsKey(ignored.uuid())) {
            return this;
        }
        Map<UUID, IgnoreEntry> next = new LinkedHashMap<>(entries);
        next.remove(ignored.uuid());
        return new IgnoreList(owner, next);
    }

    public boolean ignores(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return entries.containsKey(who.uuid());
    }

    public Optional<IgnoreScope> scopeFor(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return Optional.ofNullable(entries.get(who.uuid())).map(IgnoreEntry::scope);
    }

    public boolean blocks(PlayerRef sender, IgnoreChannel channel) {
        Objects.requireNonNull(sender, "sender");
        Objects.requireNonNull(channel, "channel");
        IgnoreEntry entry = entries.get(sender.uuid());
        if (entry == null) {
            return false;
        }
        return channel.blockedBy(entry.scope());
    }

    public List<IgnoreEntry> entries() {
        return List.copyOf(entries.values());
    }

    public int size() {
        return entries.size();
    }
}
