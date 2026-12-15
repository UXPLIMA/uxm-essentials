package com.uxplima.uxmessentials.persistence.npc;

import java.util.Objects;

import com.uxplima.uxmessentials.npc.application.port.NpcRepository;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class NpcRepositories {

    private NpcRepositories() {}

    public static NpcRepository cached(Persistence persistence) {
        return cachedConcrete(persistence);
    }

    public static CachedNpcRepository cachedConcrete(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new CachedNpcRepository(new JooqNpcRepository(persistence.dsl()));
    }
}
