package com.uxplima.uxmessentials.persistence.warps;

import static com.uxplima.uxmessentials.persistence.jooq.tables.Warps.WARPS;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WarpServerClaimer extends JooqRepository {

    public static final String UNSCOPED = com.uxplima.uxmessentials.warps.domain.Warp.UNSCOPED;

    public WarpServerClaimer(DSLContext dsl) {
        super(dsl);
    }

    public static List<String> claim(Persistence persistence, String serverId, Collection<String> localWorldUids) {
        Objects.requireNonNull(persistence, "persistence");
        return new WarpServerClaimer(persistence.dsl()).claim(serverId, localWorldUids);
    }

    public List<String> claim(String serverId, Collection<String> localWorldUids) {
        Objects.requireNonNull(serverId, "serverId");
        Objects.requireNonNull(localWorldUids, "localWorldUids");
        if (serverId.isBlank() || serverId.equals(UNSCOPED)) {
            throw new IllegalArgumentException("a warp cannot be claimed for the server '" + serverId + "'");
        }
        if (localWorldUids.isEmpty()) {
            return List.of();
        }
        Condition claimable =
                WARPS.SERVER_ID.isNull().or(WARPS.SERVER_ID.eq(UNSCOPED)).and(WARPS.WORLD.in(localWorldUids));
        return write(dsl -> {
            List<String> names = dsl.select(WARPS.NAME)
                    .from(WARPS)
                    .where(claimable)
                    .orderBy(WARPS.NAME)
                    .fetch(WARPS.NAME);
            if (names.isEmpty()) {
                return List.<String>of();
            }
            dsl.update(WARPS)
                    .set(WARPS.SERVER_ID, serverId)
                    .where(WARPS.NAME.in(names))
                    .and(claimable)
                    .execute();
            return dsl.select(WARPS.NAME)
                    .from(WARPS)
                    .where(WARPS.NAME.in(names))
                    .and(WARPS.SERVER_ID.eq(serverId))
                    .orderBy(WARPS.NAME)
                    .fetch(WARPS.NAME);
        });
    }
}
