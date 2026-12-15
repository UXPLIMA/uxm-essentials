package com.uxplima.uxmessentials.persistence.worlds;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;

public final class WorldRepositories {

    private WorldRepositories() {}

    public static WorldRepository cached(Persistence persistence, String server) {
        return cachedConcrete(persistence, server);
    }

    public static CachedWorldRepository cachedConcrete(Persistence persistence, String server) {
        Objects.requireNonNull(persistence, "persistence");
        return new CachedWorldRepository(new JooqWorldRepository(persistence.dsl(), server), server);
    }
}
