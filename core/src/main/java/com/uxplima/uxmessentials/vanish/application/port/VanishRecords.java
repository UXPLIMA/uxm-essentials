package com.uxplima.uxmessentials.vanish.application.port;

import java.time.Instant;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.vanish.domain.StoredVanish;

public interface VanishRecords {

    Optional<StoredVanish> find(UUID player);

    void save(UUID player, StoredVanish state);

    void markDeparted(UUID player, String server, Instant at);

    void markArrived(UUID player, String server, Instant at);

    void touch(Collection<UUID> players, String server, Instant at);

    void releaseHeld(String server, Instant at);

    void releaseStale(String server, Instant startedAt);
}
