package com.uxplima.uxmessentials.shared.application.port;

import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.domain.NameCase;
import com.uxplima.uxmessentials.shared.domain.NameMatch;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public interface PlayerLookup {

    Optional<PlayerRef> findOnlineByName(String name);

    default NameMatch matchOnlineByName(String name) {
        return NameMatch.of(findOnlineByName(name));
    }

    default Optional<PlayerRef> findByName(String name) {
        return findOnlineByName(name);
    }

    default NameMatch matchByName(String name) {
        return NameMatch.of(findByName(name));
    }

    default NameMatch matchByNameFromMemory(String name) {
        return matchByName(name);
    }

    Optional<PlayerRef> findByUuid(UUID uuid);

    boolean isOnline(UUID uuid);

    default NameCase nameCase() {
        return NameCase.INSENSITIVE;
    }
}
