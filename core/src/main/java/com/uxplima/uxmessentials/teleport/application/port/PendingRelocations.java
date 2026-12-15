package com.uxplima.uxmessentials.teleport.application.port;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.teleport.domain.PendingRelocation;

public interface PendingRelocations {

    void save(PendingRelocation relocation);

    Set<UUID> playersWaitingOn(String server);

    Optional<PendingRelocation> find(UUID player, String server);

    boolean claim(PendingRelocation relocation);

    void restore(PendingRelocation relocation);
}
