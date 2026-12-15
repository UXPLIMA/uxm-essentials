package com.uxplima.uxmessentials.presence.adapter.outbound.api;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.api.query.UxmPresenceQuery;
import com.uxplima.uxmessentials.api.view.UxmPresence;
import com.uxplima.uxmessentials.presence.application.port.PresenceStore;
import com.uxplima.uxmessentials.presence.domain.PlayerPresence;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PresenceQueries implements UxmPresenceQuery {

    private final PresenceStore store;

    public PresenceQueries(PresenceStore store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    @Override
    public Optional<UxmPresence> of(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return store.snapshotAll().entrySet().stream()
                .filter(entry -> entry.getKey().uuid().equals(playerId))
                .findFirst()
                .map(PresenceQueries::view);
    }

    @Override
    public boolean isAfk(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return of(playerId).map(UxmPresence::afk).orElse(false);
    }

    @Override
    public List<UxmPresence> afk() {
        return store.snapshotAll().entrySet().stream()
                .filter(entry -> entry.getValue().afk())
                .map(PresenceQueries::view)
                .toList();
    }

    private static UxmPresence view(Map.Entry<PlayerRef, PlayerPresence> entry) {
        PlayerPresence presence = entry.getValue();
        return new UxmPresence(entry.getKey().uuid(), presence.afk(), presence.afkReason(), presence.lastActivity());
    }
}
