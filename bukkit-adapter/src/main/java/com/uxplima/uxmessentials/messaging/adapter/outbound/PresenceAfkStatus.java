package com.uxplima.uxmessentials.messaging.adapter.outbound;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.messaging.application.port.AfkStatus;
import com.uxplima.uxmessentials.presence.application.port.PresenceStore;
import com.uxplima.uxmessentials.presence.domain.PlayerPresence;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PresenceAfkStatus implements AfkStatus {

    private final PresenceStore store;

    public PresenceAfkStatus(PresenceStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    @Override
    public Optional<String> afkReasonOf(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        PlayerPresence presence = store.current(who);
        if (!presence.afk()) {
            return Optional.empty();
        }
        return Optional.of(presence.afkReason().orElse(""));
    }
}
