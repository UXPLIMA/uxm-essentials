package com.uxplima.uxmessentials.persistence.teleport;

import java.time.Instant;

import com.uxplima.uxmessentials.persistence.jooq.tables.records.RtpPoolRecord;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.domain.BiomeName;
import com.uxplima.uxmessentials.teleport.domain.RtpColumn;

final class RtpPoolRows {

    private RtpPoolRows() {}

    static RtpColumn toColumn(WorldRef world, RtpPoolRecord row) {
        String biome = row.getBiome();
        return new RtpColumn(
                world,
                row.getX(),
                row.getZ(),
                biome == null ? null : BiomeName.of(biome),
                Instant.ofEpochMilli(row.getValidatedAt()));
    }

    static void apply(RtpPoolRecord record, long id, RtpColumn column) {
        record.setId(id)
                .setWorldUuid(column.world().uid().toString())
                .setX(column.x())
                .setZ(column.z())
                .setBiome(column.biome() == null ? null : column.biome().value())
                .setValidatedAt(column.validatedAt().toEpochMilli());
    }
}
