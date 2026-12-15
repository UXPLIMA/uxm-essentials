package com.uxplima.uxmessentials.migration.convert.athelion.parse;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record AthelionLocation(String world, double x, double y, double z, float yaw, float pitch) {

    public AthelionLocation {
        Objects.requireNonNull(world, "world");
    }
}
