package com.uxplima.uxmessentials.persistence.warps;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.warps.application.port.WarpCategoryRepository;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WarpRepositories {

    private WarpRepositories() {}

    public static WarpRepository cached(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new CachedWarpRepository(new JooqWarpRepository(persistence.dsl()));
    }

    public static WarpRepository uncached(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqWarpRepository(persistence.dsl());
    }

    public static CachedWarpRepository cachedConcrete(Persistence persistence) {
        return cachedConcrete(persistence, java.util.UUID::toString);
    }

    public static CachedWarpRepository cachedConcrete(
            Persistence persistence, java.util.function.Function<java.util.UUID, String> names) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(names, "names");
        return new CachedWarpRepository(new JooqWarpRepository(persistence.dsl(), names));
    }

    public static WarpCategoryRepository categories(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new CachedWarpCategoryRepository(new JooqWarpCategoryRepository(persistence.dsl()));
    }

    public static CachedWarpCategoryRepository categoriesConcrete(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new CachedWarpCategoryRepository(new JooqWarpCategoryRepository(persistence.dsl()));
    }
}
