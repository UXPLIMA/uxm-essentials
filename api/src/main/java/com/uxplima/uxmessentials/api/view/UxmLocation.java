package com.uxplima.uxmessentials.api.view;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record UxmLocation(String world, double x, double y, double z, float yaw, float pitch) {

    public UxmLocation {
        Objects.requireNonNull(world, "world");
    }

    public UxmLocation(String world, double x, double y, double z) {
        this(world, x, y, z, 0f, 0f);
    }
}
