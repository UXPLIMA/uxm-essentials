package com.uxplima.uxmessentials.persistence.menu;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.application.port.PlayerDataRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerDataRepositories {

    private PlayerDataRepositories() {}

    public static PlayerDataRepository jooq(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPlayerDataRepository(persistence.dsl());
    }
}
