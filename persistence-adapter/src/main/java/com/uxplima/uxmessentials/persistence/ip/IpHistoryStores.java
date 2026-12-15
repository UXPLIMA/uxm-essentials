package com.uxplima.uxmessentials.persistence.ip;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.application.port.IpHistoryStore;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class IpHistoryStores {

    private IpHistoryStores() {}

    public static IpHistoryStore jooq(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqIpHistoryStore(persistence.dsl());
    }
}
