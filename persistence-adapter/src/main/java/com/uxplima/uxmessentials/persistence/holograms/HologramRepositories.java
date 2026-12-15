package com.uxplima.uxmessentials.persistence.holograms;

import java.util.Objects;

import com.uxplima.uxmessentials.holograms.application.port.HologramRepository;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HologramRepositories {

    private HologramRepositories() {}

    public static HologramRepository cached(Persistence persistence) {
        return cachedConcrete(persistence);
    }

    public static CachedHologramRepository cachedConcrete(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new CachedHologramRepository(new JooqHologramRepository(persistence.dsl()));
    }
}
