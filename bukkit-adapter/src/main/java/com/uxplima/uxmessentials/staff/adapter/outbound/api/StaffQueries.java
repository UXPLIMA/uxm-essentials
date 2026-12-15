package com.uxplima.uxmessentials.staff.adapter.outbound.api;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.api.query.UxmStaffQuery;
import com.uxplima.uxmessentials.staff.adapter.outbound.StaffModeStoreImpl;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffQueries implements UxmStaffQuery {

    private final StaffModeStoreImpl store;

    public StaffQueries(StaffModeStoreImpl store) {
        this.store = Objects.requireNonNull(store, "store");
    }

    @Override
    public boolean isInStaffMode(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return store.modeOf(playerId).isPresent();
    }

    @Override
    public Optional<String> modeOf(UUID playerId) {
        Objects.requireNonNull(playerId, "playerId");
        return store.modeOf(playerId);
    }

    @Override
    public Set<UUID> inStaffMode() {
        return Set.copyOf(store.activePlayers());
    }
}
