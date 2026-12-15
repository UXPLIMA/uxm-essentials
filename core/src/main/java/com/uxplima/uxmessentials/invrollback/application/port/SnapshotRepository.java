package com.uxplima.uxmessentials.invrollback.application.port;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.invrollback.domain.Snapshot;
import com.uxplima.uxmessentials.invrollback.domain.SnapshotId;

public interface SnapshotRepository {

    void save(Snapshot snapshot);

    List<Snapshot> list(UUID owner);

    List<UUID> owners();

    Optional<Snapshot> find(SnapshotId id);

    void delete(SnapshotId id);

    int deleteBeyondCount(UUID owner, int keep);

    int deleteOlderThan(Instant cutoff);
}
