package com.uxplima.uxmessentials.persistence.moderation;

import static com.uxplima.uxmessentials.persistence.jooq.tables.ModerationJailLocations.MODERATION_JAIL_LOCATIONS;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.domain.StoredJail;
import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.persistence.runtime.Persistence;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class JailServerClaimer extends JooqRepository {

    public static final String UNSCOPED = StoredJail.UNSCOPED;

    public JailServerClaimer(DSLContext dsl) {
        super(dsl);
    }

    public static List<String> foreign(Persistence persistence, String serverId, Collection<String> localWorldUids) {
        Objects.requireNonNull(persistence, "persistence");
        return new JailServerClaimer(persistence.dsl()).foreign(serverId, localWorldUids);
    }

    public static List<String> claim(Persistence persistence, String serverId, Collection<String> localWorldUids) {
        Objects.requireNonNull(persistence, "persistence");
        return new JailServerClaimer(persistence.dsl()).claim(serverId, localWorldUids);
    }

    public List<String> claim(String serverId, Collection<String> localWorldUids) {
        Objects.requireNonNull(serverId, "serverId");
        Objects.requireNonNull(localWorldUids, "localWorldUids");
        if (serverId.isBlank() || serverId.equals(UNSCOPED)) {
            throw new IllegalArgumentException("a jail cannot be claimed for the server '" + serverId + "'");
        }
        if (localWorldUids.isEmpty()) {
            return List.of();
        }
        Condition claimable = MODERATION_JAIL_LOCATIONS
                .SERVER_ID
                .isNull()
                .or(MODERATION_JAIL_LOCATIONS.SERVER_ID.eq(UNSCOPED))
                .and(MODERATION_JAIL_LOCATIONS.WORLD.in(localWorldUids));
        return write(dsl -> {
            List<String> names = dsl.select(MODERATION_JAIL_LOCATIONS.NAME)
                    .from(MODERATION_JAIL_LOCATIONS)
                    .where(claimable)
                    .orderBy(MODERATION_JAIL_LOCATIONS.NAME)
                    .fetch(MODERATION_JAIL_LOCATIONS.NAME);
            if (names.isEmpty()) {
                return List.<String>of();
            }
            dsl.update(MODERATION_JAIL_LOCATIONS)
                    .set(MODERATION_JAIL_LOCATIONS.SERVER_ID, serverId)
                    .where(MODERATION_JAIL_LOCATIONS.NAME.in(names))
                    .and(claimable)
                    .execute();
            return dsl.select(MODERATION_JAIL_LOCATIONS.NAME)
                    .from(MODERATION_JAIL_LOCATIONS)
                    .where(MODERATION_JAIL_LOCATIONS.NAME.in(names))
                    .and(MODERATION_JAIL_LOCATIONS.SERVER_ID.eq(serverId))
                    .orderBy(MODERATION_JAIL_LOCATIONS.NAME)
                    .fetch(MODERATION_JAIL_LOCATIONS.NAME);
        });
    }

    public List<String> foreign(String serverId, Collection<String> localWorldUids) {
        Objects.requireNonNull(serverId, "serverId");
        Objects.requireNonNull(localWorldUids, "localWorldUids");
        if (localWorldUids.isEmpty()) {
            return List.of();
        }
        return read(dsl -> dsl.select(MODERATION_JAIL_LOCATIONS.NAME)
                .from(MODERATION_JAIL_LOCATIONS)
                .where(MODERATION_JAIL_LOCATIONS.WORLD.in(localWorldUids))
                .and(MODERATION_JAIL_LOCATIONS.SERVER_ID.isNotNull())
                .and(MODERATION_JAIL_LOCATIONS.SERVER_ID.ne(UNSCOPED))
                .and(MODERATION_JAIL_LOCATIONS.SERVER_ID.ne(serverId))
                .orderBy(MODERATION_JAIL_LOCATIONS.NAME)
                .fetch(MODERATION_JAIL_LOCATIONS.NAME));
    }
}
