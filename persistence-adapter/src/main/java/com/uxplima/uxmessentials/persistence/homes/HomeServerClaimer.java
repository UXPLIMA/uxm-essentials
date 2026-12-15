package com.uxplima.uxmessentials.persistence.homes;

import static com.uxplima.uxmessentials.persistence.jooq.tables.Homes.HOMES;

import java.util.Collection;
import java.util.Objects;

import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HomeServerClaimer extends JooqRepository {

    public static final String UNSCOPED = Home.UNSCOPED;

    public HomeServerClaimer(DSLContext dsl) {
        super(dsl);
    }

    public static int claim(Persistence persistence, String serverId, Collection<String> localWorldUids) {
        Objects.requireNonNull(persistence, "persistence");
        return new HomeServerClaimer(persistence.dsl()).claim(serverId, localWorldUids);
    }

    public int claim(String serverId, Collection<String> localWorldUids) {
        Objects.requireNonNull(serverId, "serverId");
        Objects.requireNonNull(localWorldUids, "localWorldUids");
        if (serverId.isBlank() || serverId.equals(UNSCOPED)) {
            throw new IllegalArgumentException("a home cannot be claimed for the server '" + serverId + "'");
        }
        if (localWorldUids.isEmpty()) {
            return 0;
        }
        Condition claimable =
                HOMES.SERVER_ID.isNull().or(HOMES.SERVER_ID.eq(UNSCOPED)).and(HOMES.WORLD.in(localWorldUids));
        return write(dsl -> dsl.update(HOMES)
                .set(HOMES.SERVER_ID, serverId)
                .where(claimable)
                .execute());
    }
}
