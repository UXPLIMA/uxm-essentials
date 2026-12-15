package com.uxplima.uxmessentials.persistence.playerwarps;

import static com.uxplima.uxmessentials.persistence.jooq.tables.PlayerWarps.PLAYER_WARPS;

import java.util.Collection;
import java.util.Objects;

import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerWarpServerClaimer extends JooqRepository {

    public PlayerWarpServerClaimer(DSLContext dsl) {
        super(dsl);
    }

    public static int claim(Persistence persistence, String serverId, Collection<String> localWorldUids) {
        Objects.requireNonNull(persistence, "persistence");
        return new PlayerWarpServerClaimer(persistence.dsl()).claim(serverId, localWorldUids);
    }

    public int claim(String serverId, Collection<String> localWorldUids) {
        Objects.requireNonNull(serverId, "serverId");
        Objects.requireNonNull(localWorldUids, "localWorldUids");
        if (serverId.isBlank()) {
            throw new IllegalArgumentException("serverId must not be blank");
        }
        if (localWorldUids.isEmpty()) {
            return 0;
        }
        return write(dsl -> dsl.update(PLAYER_WARPS)
                .set(PLAYER_WARPS.SERVER_ID, serverId)
                .where(PLAYER_WARPS.SERVER_ID.isNull())
                .and(PLAYER_WARPS.WORLD.in(localWorldUids))
                .execute());
    }
}
