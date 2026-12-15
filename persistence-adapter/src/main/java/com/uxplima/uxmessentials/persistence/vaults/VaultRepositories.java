package com.uxplima.uxmessentials.persistence.vaults;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.vaults.application.port.VaultItemReturns;
import com.uxplima.uxmessentials.vaults.application.port.VaultRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VaultRepositories {

    private VaultRepositories() {}

    public static VaultRepository cached(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new CachedVaultRepository(new JooqVaultRepository(persistence.dsl()));
    }

    public static CachedVaultRepository cachedConcrete(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new CachedVaultRepository(new JooqVaultRepository(persistence.dsl()));
    }

    public static VaultItemReturns itemReturns(Persistence persistence, Clock clock) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqVaultItemReturns(persistence.dsl(), clock);
    }
}
