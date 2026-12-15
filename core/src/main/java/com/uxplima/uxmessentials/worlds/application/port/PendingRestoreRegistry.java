package com.uxplima.uxmessentials.worlds.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.worlds.domain.PendingRestore;
import com.uxplima.uxmessentials.worlds.domain.WorldName;

public interface PendingRestoreRegistry {

    void stage(PendingRestore pending);

    Optional<PendingRestore> take(WorldName world, UUID requester);

    Optional<PendingRestore> peek(UUID requester);
}
