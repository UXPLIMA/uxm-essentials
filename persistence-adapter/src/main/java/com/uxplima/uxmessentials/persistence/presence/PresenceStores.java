package com.uxplima.uxmessentials.persistence.presence;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.presence.application.port.NickRecords;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PresenceStores {

    private PresenceStores() {}

    public static NickRecords nicks(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqNickRecords(persistence.dsl());
    }
}
