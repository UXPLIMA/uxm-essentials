package com.uxplima.uxmessentials.persistence.skin;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.skin.application.port.SkinRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SkinRepositories {

    private SkinRepositories() {}

    public static SkinRepository jooq(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqSkinRepository(persistence.dsl());
    }

    public static CachedSkinRepository cached(Persistence persistence) {
        return new CachedSkinRepository(jooq(persistence));
    }
}
