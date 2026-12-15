package com.uxplima.uxmessentials.persistence.teleport;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.teleport.application.port.PendingRelocations;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PendingRelocationStores {

    private PendingRelocationStores() {}

    public static PendingRelocations of(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPendingRelocations(persistence.dsl());
    }
}
