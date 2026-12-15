package com.uxplima.uxmessentials.vanish.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.vanish.application.port.NetworkVanishStore;
import com.uxplima.uxmessentials.vanish.application.port.VanishStore;
import com.uxplima.uxmessentials.vanish.domain.StoredVanish;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;

public final class JoinVanishReconciler {

    private final NetworkVanishStore network;
    private final VanishStore store;

    public JoinVanishReconciler(NetworkVanishStore network, VanishStore store) {
        this.network = Objects.requireNonNull(network, "network");
        this.store = Objects.requireNonNull(store, "store");
    }

    public Optional<VanishLevel> reconcile(UUID joiner, Optional<StoredVanish> stored) {
        Objects.requireNonNull(joiner, "joiner");
        Objects.requireNonNull(stored, "stored");
        Optional<VanishLevel> level = network.levelOf(joiner)
                .or(() -> stored.filter(StoredVanish::vanished).map(StoredVanish::levelOrDefault));
        level.ifPresent(found -> store.vanish(joiner, found));
        return level;
    }
}
