package com.uxplima.uxmessentials.persistence.hop;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.shared.application.hop.port.PendingHopStore;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HopStores {

    private HopStores() {}

    public static PendingHopStore pending(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqPendingHopStore(persistence.dsl());
    }
}
