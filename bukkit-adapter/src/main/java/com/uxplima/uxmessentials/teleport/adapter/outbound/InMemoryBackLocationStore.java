package com.uxplima.uxmessentials.teleport.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.teleport.application.port.BackLocationStore;
import com.uxplima.uxmessentials.teleport.domain.BackLocation;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class InMemoryBackLocationStore implements BackLocationStore {

    private final ConcurrentHashMap<UUID, BackLocation> captures = new ConcurrentHashMap<>();

    @Override
    public void capture(PlayerRef who, BackLocation location) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(location, "location");
        captures.put(who.uuid(), location);
    }

    @Override
    public Optional<BackLocation> current(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return Optional.ofNullable(captures.get(who.uuid()));
    }

    @Override
    public void clear(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        captures.remove(who.uuid());
    }

    public void clear() {
        captures.clear();
    }
}
