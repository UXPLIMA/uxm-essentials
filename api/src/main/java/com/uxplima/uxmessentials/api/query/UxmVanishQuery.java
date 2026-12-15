package com.uxplima.uxmessentials.api.query;

import java.util.Set;
import java.util.UUID;

public interface UxmVanishQuery {

    boolean isVanished(UUID playerId);

    Set<UUID> vanished();

    int levelOf(UUID playerId);

    boolean canSee(UUID viewerId, UUID targetId);
}
