package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ForcedWorldEntryMarker {

    private final Set<UUID> pending = ConcurrentHashMap.newKeySet();

    public void mark(UUID player) {
        pending.add(Objects.requireNonNull(player, "player"));
    }

    public boolean consume(UUID player) {
        return pending.remove(Objects.requireNonNull(player, "player"));
    }
}
