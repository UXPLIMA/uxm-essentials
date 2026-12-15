package com.uxplima.uxmessentials.api.query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.api.view.UxmPresence;

public interface UxmPresenceQuery {

    Optional<UxmPresence> of(UUID playerId);

    boolean isAfk(UUID playerId);

    List<UxmPresence> afk();
}
