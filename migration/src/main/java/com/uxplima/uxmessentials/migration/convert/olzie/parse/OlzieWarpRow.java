package com.uxplima.uxmessentials.migration.convert.olzie.parse;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

public record OlzieWarpRow(
        long id,
        @Nullable String ownerUuid,
        @Nullable String world,
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        String name,
        @Nullable String description,
        @Nullable String category,
        @Nullable String icon,
        long visits,
        long date,
        double cost,
        @Nullable String password,
        boolean whitelistEnabled,
        boolean locked) {

    public OlzieWarpRow {
        Objects.requireNonNull(name, "name");
    }
}
