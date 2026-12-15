package com.uxplima.uxmessentials.persistence.lookup;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.application.port.KnownAccounts;
import com.uxplima.uxmessentials.shared.application.port.PlayerNameRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerNameRepositories {

    private PlayerNameRepositories() {}

    public static PlayerNameRepository jooq(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPlayerNameRepository(persistence.dsl());
    }

    public static KnownAccounts known(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqKnownAccounts(persistence.dsl());
    }
}
