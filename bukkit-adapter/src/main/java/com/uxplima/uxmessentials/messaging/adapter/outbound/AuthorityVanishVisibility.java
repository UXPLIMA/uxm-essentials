package com.uxplima.uxmessentials.messaging.adapter.outbound;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

import com.uxplima.uxmessentials.messaging.application.port.VanishVisibility;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.port.NetworkVanishStore;
import com.uxplima.uxmessentials.vanish.application.port.VanishLevelResolver;
import com.uxplima.uxmessentials.vanish.application.port.VanishStore;
import com.uxplima.uxmessentials.vanish.domain.VanishLevels;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AuthorityVanishVisibility implements VanishVisibility {

    private final VanishStore store;
    private final NetworkVanishStore network;
    private final VanishLevelResolver levels;
    private final Predicate<UUID> onlineHere;

    public AuthorityVanishVisibility(
            VanishStore store, NetworkVanishStore network, VanishLevelResolver levels, Predicate<UUID> onlineHere) {
        this.store = Objects.requireNonNull(store, "store");
        this.network = Objects.requireNonNull(network, "network");
        this.levels = Objects.requireNonNull(levels, "levels");
        this.onlineHere = Objects.requireNonNull(onlineHere, "onlineHere");
    }

    @Override
    public boolean isHiddenFrom(PlayerRef viewer, PlayerRef target) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        if (viewer.equals(target)) {
            return false;
        }
        int seeLevel = levels.seeLevel(viewer);
        if (onlineHere.test(target.uuid())) {
            return !store.snapshot().canSee(viewer.uuid(), target.uuid(), seeLevel);
        }
        return network.levelOf(target.uuid())
                .filter(level -> !VanishLevels.sees(seeLevel, level))
                .isPresent();
    }

    @Override
    public int seeLevel(PlayerRef viewer) {
        return levels.seeLevel(Objects.requireNonNull(viewer, "viewer"));
    }

    @Override
    public boolean isHiddenHereFrom(PlayerRef viewer, int viewerSeeLevel, PlayerRef target) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        return !store.snapshot().canSee(viewer.uuid(), target.uuid(), viewerSeeLevel);
    }
}
