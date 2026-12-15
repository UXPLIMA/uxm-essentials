package com.uxplima.uxmessentials.worlds.application.port;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.Position;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.worlds.domain.DimensionKey;
import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldEnvironment;
import com.uxplima.uxmessentials.worlds.domain.WorldError;
import com.uxplima.uxmessentials.worlds.domain.WorldName;

public interface WorldEngine {

    Result<Unit, WorldError> create(ManagedWorld world);

    Result<Unit, WorldError> load(ManagedWorld world);

    Result<Unit, WorldError> unload(WorldName name, boolean save);

    Result<Unit, WorldError> deleteFiles(WorldName name);

    Optional<DetectedWorld> scanFolder(WorldName name);

    default Optional<DetectedWorld> scanFolder(WorldName name, Optional<DimensionKey> dimension) {
        return scanFolder(name);
    }

    boolean exists(WorldName name);

    default boolean exists(WorldName name, Optional<DimensionKey> dimension) {
        return exists(name);
    }

    boolean isLoaded(WorldName name);

    Set<WorldName> loadedWorldNames();

    Optional<WorldName> defaultWorldName();

    Optional<UUID> uidOf(WorldName name);

    int playerCount(WorldName name);

    Optional<Position> spawnPoint(WorldName name);

    record DetectedWorld(WorldEnvironment environment, Optional<Long> seed) {}
}
