package com.uxplima.uxmessentials.worlds.domain;

import java.util.Objects;

public record PortalDestination(WorldName world, double x, double y, double z) {

    public PortalDestination {
        Objects.requireNonNull(world, "world");
        requireFinite(x, "x");
        requireFinite(y, "y");
        requireFinite(z, "z");
    }

    private static void requireFinite(double value, String field) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(field + " must be finite: " + value);
        }
    }
}
