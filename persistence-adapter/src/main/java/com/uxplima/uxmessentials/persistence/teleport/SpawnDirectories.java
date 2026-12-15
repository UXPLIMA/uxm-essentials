package com.uxplima.uxmessentials.persistence.teleport;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.teleport.application.port.SpawnDirectory;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SpawnDirectories {

    private SpawnDirectories() {}

    public static SpawnDirectory jooq(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqSpawnDirectory(persistence.dsl());
    }

    public static CachedSpawnDirectory cachedConcrete(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        JooqSpawnDirectory durable = new JooqSpawnDirectory(persistence.dsl());
        return new CachedSpawnDirectory(durable, () -> java.util.Optional.of(durable.snapshot()));
    }
}
