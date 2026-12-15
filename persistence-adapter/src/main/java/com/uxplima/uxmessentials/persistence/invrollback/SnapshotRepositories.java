package com.uxplima.uxmessentials.persistence.invrollback;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.invrollback.application.port.PendingRestores;
import com.uxplima.uxmessentials.invrollback.application.port.SnapshotRepository;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SnapshotRepositories {

    private SnapshotRepositories() {}

    public static SnapshotRepository jooq(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqSnapshotRepository(persistence.dsl());
    }

    public static PendingRestores pendingRestores(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPendingRestores(persistence.dsl(), Clock.systemUTC());
    }
}
