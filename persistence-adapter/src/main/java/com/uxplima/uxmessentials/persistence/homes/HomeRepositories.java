package com.uxplima.uxmessentials.persistence.homes;

import java.util.Objects;

import com.uxplima.uxmessentials.homes.application.port.HomeInviteRepository;
import com.uxplima.uxmessentials.homes.application.port.HomeRepository;
import com.uxplima.uxmessentials.homes.application.port.HomeServers;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HomeRepositories {

    private HomeRepositories() {}

    public static HomeRepository cached(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new CachedHomeRepository(new JooqHomeRepository(persistence.dsl()));
    }

    public static CachedHomeRepository cachedConcrete(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new CachedHomeRepository(new JooqHomeRepository(persistence.dsl()));
    }

    public static HomeInviteRepository homeInviteRepository(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqHomeInviteRepository(persistence.dsl());
    }

    public static HomeServers servers(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqHomeServers(persistence.dsl());
    }
}
