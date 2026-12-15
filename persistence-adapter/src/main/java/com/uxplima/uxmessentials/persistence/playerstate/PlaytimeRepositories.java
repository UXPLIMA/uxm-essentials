package com.uxplima.uxmessentials.persistence.playerstate;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.playerstate.application.port.PlaytimeRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlaytimeRepositories {

    private PlaytimeRepositories() {}

    public static PlaytimeRepository jooq(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPlaytimeRepository(persistence.dsl());
    }
}
