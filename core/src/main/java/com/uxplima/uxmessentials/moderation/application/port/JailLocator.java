package com.uxplima.uxmessentials.moderation.application.port;

import java.util.Objects;
import java.util.Optional;

public interface JailLocator {

    Optional<JailCoords> locate(String jail);

    record JailCoords(String world, int x, int y, int z) {
        public JailCoords {
            Objects.requireNonNull(world, "world");
        }
    }
}
