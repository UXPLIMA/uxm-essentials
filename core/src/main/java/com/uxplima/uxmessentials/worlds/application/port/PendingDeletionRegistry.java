package com.uxplima.uxmessentials.worlds.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.worlds.domain.PendingDeletion;
import com.uxplima.uxmessentials.worlds.domain.WorldName;

public interface PendingDeletionRegistry {

    void stage(PendingDeletion pending);

    Optional<PendingDeletion> take(WorldName name, UUID requester);

    Optional<PendingDeletion> peek(UUID requester);

    void clear(WorldName name);
}
