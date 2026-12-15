package com.uxplima.uxmessentials.persistence.ranks;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.ranks.application.port.PendingRankActions;
import com.uxplima.uxmessentials.ranks.application.port.PlayerRankRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerRankRepositories {

    private PlayerRankRepositories() {}

    public static PlayerRankRepository jooq(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPlayerRankRepository(persistence.dsl(), Clock.systemUTC());
    }

    public static PendingRankActions pendingActions(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPendingRankActions(persistence.dsl(), Clock.systemUTC());
    }
}
