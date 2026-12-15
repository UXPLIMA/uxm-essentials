package com.uxplima.uxmessentials.invrollback.application;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.invrollback.application.port.SnapshotRepository;
import com.uxplima.uxmessentials.invrollback.domain.Snapshot;
import com.uxplima.uxmessentials.invrollback.domain.SnapshotCause;

public final class CaptureSnapshot {

    private final SnapshotRepository repository;
    private final int maxPerPlayer;

    public CaptureSnapshot(SnapshotRepository repository, int maxPerPlayer) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.maxPerPlayer = maxPerPlayer;
    }

    public Snapshot capture(UUID owner, SnapshotCause cause, byte[] contents, Instant createdAt) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(cause, "cause");
        Objects.requireNonNull(contents, "contents");
        Objects.requireNonNull(createdAt, "createdAt");
        Snapshot snapshot = Snapshot.capture(owner, cause, createdAt, contents);
        repository.save(snapshot);
        if (maxPerPlayer > 0) {
            repository.deleteBeyondCount(owner, maxPerPlayer);
        }
        return snapshot;
    }
}
