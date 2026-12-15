package com.uxplima.uxmessentials.itemworld.adapter.outbound;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PowertoolToggleStore {

    private final Set<UUID> disabled = ConcurrentHashMap.newKeySet();

    public boolean toggle(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        if (disabled.remove(who.uuid())) {
            return true;
        }
        disabled.add(who.uuid());
        return false;
    }

    public boolean enabled(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return !disabled.contains(who.uuid());
    }

    public void forget(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        disabled.remove(who.uuid());
    }
}
