package com.uxplima.uxmessentials.vanish.application;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.port.NetworkVanishStore;
import com.uxplima.uxmessentials.vanish.application.port.VanishLevelResolver;
import com.uxplima.uxmessentials.vanish.application.port.VanishStore;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;
import com.uxplima.uxmessentials.vanish.domain.VanishState;

public final class ListVanished {

    private final VanishStore store;
    private final VanishLevelResolver levels;
    private final NetworkVanishStore network;

    public ListVanished(VanishStore store, VanishLevelResolver levels, NetworkVanishStore network) {
        this.store = Objects.requireNonNull(store, "store");
        this.levels = Objects.requireNonNull(levels, "levels");
        this.network = Objects.requireNonNull(network, "network");
    }

    public List<UUID> visibleTo(PlayerRef caller) {
        Objects.requireNonNull(caller, "caller");
        int seeLevel = levels.seeLevel(caller);
        VanishState state = merged();
        return state.vanishedIds().stream()
                .filter(id -> state.canSee(caller.uuid(), id, seeLevel))
                .sorted(Comparator.comparing(UUID::toString))
                .toList();
    }

    private VanishState merged() {
        Map<UUID, VanishLevel> combined = new HashMap<>(network.levels());
        combined.putAll(store.snapshot().vanished());
        return new VanishState(combined);
    }
}
