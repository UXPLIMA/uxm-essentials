package com.uxplima.uxmessentials.persistence.vanish;

import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.vanish.application.port.VanishRecords;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VanishRecordStores {

    private VanishRecordStores() {}

    public static VanishRecords jooq(Persistence persistence) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqVanishRecords(persistence.dsl());
    }
}
