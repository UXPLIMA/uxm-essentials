package com.uxplima.uxmessentials.persistence.teleport;

import java.util.UUID;

import com.uxplima.uxmessentials.persistence.jooq.tables.records.TeleportMainSpawnRecord;
import com.uxplima.uxmessentials.persistence.jooq.tables.records.TeleportNamedSpawnsRecord;
import com.uxplima.uxmessentials.persistence.jooq.tables.records.TeleportSpawnMirrorsRecord;
import com.uxplima.uxmessentials.persistence.jooq.tables.records.TeleportSpawnsRecord;
import com.uxplima.uxmessentials.persistence.runtime.StoredScope;
import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.ServerScope;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.domain.SpawnMirror;
import org.jspecify.annotations.Nullable;

final class SpawnRows {

    private SpawnRows() {}

    static Position toPosition(TeleportSpawnsRecord row) {
        WorldRef world = new WorldRef(UUID.fromString(row.getWorld()), row.getWorldName());
        return new Position(world, row.getX(), row.getY(), row.getZ(), row.getYaw(), row.getPitch());
    }

    static Position toPosition(TeleportMainSpawnRecord row) {
        WorldRef world = new WorldRef(UUID.fromString(row.getWorld()), row.getWorldName());
        return new Position(world, row.getX(), row.getY(), row.getZ(), row.getYaw(), row.getPitch());
    }

    static Position toPosition(TeleportNamedSpawnsRecord row) {
        WorldRef world = new WorldRef(UUID.fromString(row.getWorld()), row.getWorldName());
        return new Position(world, row.getX(), row.getY(), row.getZ(), row.getYaw(), row.getPitch());
    }

    static SpawnMirror toMirror(TeleportSpawnMirrorsRecord row) {
        return new SpawnMirror(UUID.fromString(row.getSourceWorld()), UUID.fromString(row.getTargetWorld()));
    }

    static void apply(TeleportSpawnsRecord record, Position spawn, long savedAtEpochMillis) {
        record.setWorld(spawn.world().uid().toString())
                .setWorldName(spawn.world().name())
                .setX(spawn.x())
                .setY(spawn.y())
                .setZ(spawn.z())
                .setYaw(spawn.yaw())
                .setPitch(spawn.pitch())
                .setCreatedAt(savedAtEpochMillis);
    }

    static void applyMain(
            TeleportMainSpawnRecord record,
            int id,
            @Nullable ServerScope scope,
            Position spawn,
            long savedAtEpochMillis) {
        record.setId(id)
                .setScope(StoredScope.write(scope))
                .setWorld(spawn.world().uid().toString())
                .setWorldName(spawn.world().name())
                .setX(spawn.x())
                .setY(spawn.y())
                .setZ(spawn.z())
                .setYaw(spawn.yaw())
                .setPitch(spawn.pitch())
                .setCreatedAt(savedAtEpochMillis);
    }

    static void applyNamed(TeleportNamedSpawnsRecord record, String name, Position spawn, long savedAtEpochMillis) {
        record.setName(name)
                .setWorld(spawn.world().uid().toString())
                .setWorldName(spawn.world().name())
                .setX(spawn.x())
                .setY(spawn.y())
                .setZ(spawn.z())
                .setYaw(spawn.yaw())
                .setPitch(spawn.pitch())
                .setCreatedAt(savedAtEpochMillis);
    }

    static void applyMirror(TeleportSpawnMirrorsRecord record, SpawnMirror mirror, long savedAtEpochMillis) {
        record.setSourceWorld(mirror.sourceWorld().toString())
                .setTargetWorld(mirror.targetWorld().toString())
                .setCreatedAt(savedAtEpochMillis);
    }
}
