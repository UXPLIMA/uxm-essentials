package com.uxplima.uxmessentials.worlds.domain;

import java.util.Objects;

public final class PortalScaling {

    private PortalScaling() {}

    public static double scale(WorldEnvironment from, WorldEnvironment to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        return coordinateScale(from) / coordinateScale(to);
    }

    private static double coordinateScale(WorldEnvironment env) {
        return env == WorldEnvironment.NETHER ? 8.0 : 1.0;
    }
}
