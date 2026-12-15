package com.uxplima.uxmessentials.persistence.security;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.security.application.port.AttemptStore;
import com.uxplima.uxmessentials.security.application.port.TrustStore;
import com.uxplima.uxmessentials.security.application.port.VerifiedSessions;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TrustStores {

    private TrustStores() {}

    public static TrustStore jooq(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqTrustStore(persistence.dsl());
    }

    public static AttemptStore attempts(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqAttemptStore(persistence.dsl());
    }

    public static VerifiedSessions sessions(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqVerifiedSessions(persistence.dsl());
    }
}
