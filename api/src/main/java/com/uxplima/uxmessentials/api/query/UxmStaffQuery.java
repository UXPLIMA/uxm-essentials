package com.uxplima.uxmessentials.api.query;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface UxmStaffQuery {

    boolean isInStaffMode(UUID playerId);

    Optional<String> modeOf(UUID playerId);

    Set<UUID> inStaffMode();
}
