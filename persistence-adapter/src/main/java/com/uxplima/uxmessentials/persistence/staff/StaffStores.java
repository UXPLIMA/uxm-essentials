package com.uxplima.uxmessentials.persistence.staff;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import com.uxplima.uxmessentials.staff.application.port.StaffLoadoutRepository;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class StaffStores {

    private StaffStores() {}

    public static StaffLoadoutRepository loadouts(Persistence persistence, Clock clock, String serverId) {
        Objects.requireNonNull(persistence, "persistence");
        Objects.requireNonNull(clock, "clock");
        Objects.requireNonNull(serverId, "serverId");
        return new JooqStaffLoadoutRepository(persistence.dsl(), clock, serverId);
    }

    public static StaffLoadoutAdoption adoptLoadouts(Persistence persistence, String serverId) {
        Objects.requireNonNull(persistence, "persistence");
        return new JooqStaffLoadoutRepository(persistence.dsl(), Clock.systemUTC(), serverId).adopt();
    }
}
