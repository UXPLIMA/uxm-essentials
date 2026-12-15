package com.uxplima.uxmessentials.itemworld.adapter.outbound;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UnlimitedPlacementStore {

    private final Set<UUID> enabled = ConcurrentHashMap.newKeySet();

    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        if (enabled.remove(who.uuid())) {
            return false;
        }
        enabled.add(who.uuid());
        return true;
    }

    public boolean enabled(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return enabled.contains(who.uuid());
    }

    public void forget(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        enabled.remove(who.uuid());
    }
}
