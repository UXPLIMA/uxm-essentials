package com.uxplima.uxmessentials.migration.convert.ax.parse;

import java.util.Objects;

import org.jspecify.annotations.Nullable;

public record AxWarpRow(
        int id,
        int ownerId,
        @Nullable String world,
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        String name,
        @Nullable String description,
        @Nullable String category,
        @Nullable String material,
        long created,
        @Nullable String currency,
        double price,
        double earnedMoney,
        int access) {

    public AxWarpRow {
        Objects.requireNonNull(name, "name");
    }
}
