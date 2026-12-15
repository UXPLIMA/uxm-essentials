package com.uxplima.uxmessentials.teleport.application.port;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

public interface LogoutPositions {

    LogoutPositions UNAVAILABLE = player -> {
        throw new Unreadable("the saved player data of this server cannot be read");
    };

    Optional<SavedSpot> read(UUID player);

    record SavedSpot(
            @Nullable UUID worldUid, @Nullable String dimension, double x, double y, double z, float yaw, float pitch) {

        public SavedSpot {
            if (worldUid == null && dimension == null) {
                throw new IllegalArgumentException("a saved position names its world by uid or by dimension");
            }
        }

        public static SavedSpot inWorld(UUID worldUid, double x, double y, double z, float yaw, float pitch) {
            return new SavedSpot(Objects.requireNonNull(worldUid, "worldUid"), null, x, y, z, yaw, pitch);
        }

        public static SavedSpot inDimension(String dimension, double x, double y, double z, float yaw, float pitch) {
            return new SavedSpot(null, Objects.requireNonNull(dimension, "dimension"), x, y, z, yaw, pitch);
        }
    }

    final class Unreadable extends RuntimeException {

        private static final long serialVersionUID = 1L;

        public Unreadable(String message) {
            super(message);
        }
    }
}
