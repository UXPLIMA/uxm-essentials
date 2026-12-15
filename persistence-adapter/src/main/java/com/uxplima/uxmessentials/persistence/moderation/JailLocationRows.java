package com.uxplima.uxmessentials.persistence.moderation;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.domain.StoredJail;
import com.uxplima.uxmessentials.persistence.jooq.tables.ModerationJailLocations;
import com.uxplima.uxmessentials.persistence.jooq.tables.records.ModerationJailLocationsRecord;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jooq.Record;
import org.jspecify.annotations.Nullable;

final class JailLocationRows {

    private static final ModerationJailLocations JAILS = ModerationJailLocations.MODERATION_JAIL_LOCATIONS;

    private JailLocationRows() {}

    static StoredJail toStoredJail(Record row) {
        WorldRef world = new WorldRef(UUID.fromString(row.get(JAILS.WORLD)), row.get(JAILS.WORLD_NAME));
        Position location = new Position(
                world, row.get(JAILS.X), row.get(JAILS.Y), row.get(JAILS.Z), row.get(JAILS.YAW), row.get(JAILS.PITCH));
        return new StoredJail(row.get(JAILS.NAME), location, serverOf(row.get(JAILS.SERVER_ID)));
    }

    private static Optional<String> serverOf(@Nullable String stored) {
        if (stored == null || stored.isBlank() || stored.equals(StoredJail.UNSCOPED)) {
            return Optional.empty();
        }
        return Optional.of(stored);
    }

    static void apply(ModerationJailLocationsRecord record, StoredJail jail, long savedAtEpochMillis) {
        Position location = jail.location();
        record.setName(jail.name())
                .setWorld(location.world().uid().toString())
                .setWorldName(location.world().name())
                .setX(location.x())
                .setY(location.y())
                .setZ(location.z())
                .setYaw(location.yaw())
                .setPitch(location.pitch())
                .setServerId(jail.server().orElse(null))
                .setCreatedAt(savedAtEpochMillis);
    }
}
