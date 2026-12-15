package com.uxplima.uxmessentials.playerstate.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.AfkStatus;
import com.uxplima.uxmessentials.presence.application.port.PresenceStore;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PresenceAfkStatus implements AfkStatus {

    private final PresenceStore store;

    public PresenceAfkStatus(PresenceStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    @Override
    public boolean isAfk(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        return store.current(who).afk();
    }
}
