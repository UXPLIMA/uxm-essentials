package com.uxplima.uxmessentials.migration.convert.essentialsx.parse;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record EssXLocation(String world, double x, double y, double z, float yaw, float pitch) {

    public EssXLocation {
        Objects.requireNonNull(world, "world");
    }
}
