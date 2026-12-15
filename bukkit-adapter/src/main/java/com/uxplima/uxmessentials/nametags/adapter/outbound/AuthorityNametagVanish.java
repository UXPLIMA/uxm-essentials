package com.uxplima.uxmessentials.nametags.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.nametags.application.port.NametagVanish;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.port.VanishLevelResolver;
import com.uxplima.uxmessentials.vanish.application.port.VanishStore;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AuthorityNametagVanish implements NametagVanish {

    private final VanishStore store;
    private final VanishLevelResolver levels;

    public AuthorityNametagVanish(VanishStore store, VanishLevelResolver levels) {
        this.store = Objects.requireNonNull(store, "store");
        this.levels = Objects.requireNonNull(levels, "levels");
    }

    @Override
    public boolean canSee(PlayerRef viewer, PlayerRef wearer) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(wearer, "wearer");
        return store.snapshot().canSee(viewer.uuid(), wearer.uuid(), levels.seeLevel(viewer));
    }
}
