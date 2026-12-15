package com.uxplima.uxmessentials.invrollback.application;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.invrollback.application.port.PendingRestores;
import com.uxplima.uxmessentials.invrollback.application.port.SnapshotRepository;
import com.uxplima.uxmessentials.invrollback.domain.Snapshot;
import com.uxplima.uxmessentials.invrollback.domain.SnapshotCause;
import com.uxplima.uxmessentials.invrollback.domain.SnapshotId;

public final class RestoreSnapshot {

    private final SnapshotRepository repository;
    private final CaptureSnapshot safetyCapture;
    private final PendingRestores pending;

    public RestoreSnapshot(SnapshotRepository repository, CaptureSnapshot safetyCapture, PendingRestores pending) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.safetyCapture = Objects.requireNonNull(safetyCapture, "safetyCapture");
        this.pending = Objects.requireNonNull(pending, "pending");
    }

    public Optional<Snapshot> restore(UUID target, SnapshotId id, byte[] currentContents, Instant now) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(currentContents, "currentContents");
        Objects.requireNonNull(now, "now");
        Optional<Snapshot> chosen = repository.find(id);
        if (chosen.isEmpty()) {
            return Optional.empty();
        }
        safetyCapture.capture(target, SnapshotCause.RESTORE, currentContents, now);
        return chosen;
    }

    public Optional<Snapshot> keepForNextJoin(UUID target, SnapshotId id) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(id, "id");
        Optional<Snapshot> chosen = repository.find(id);
        chosen.ifPresent(snapshot -> pending.keep(target, snapshot));
        return chosen;
    }

    public List<Snapshot> takeKept(UUID target) {
        Objects.requireNonNull(target, "target");
        return pending.take(target);
    }

    public void keepAgain(UUID target, List<Snapshot> snapshots) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(snapshots, "snapshots");
        for (Snapshot snapshot : snapshots) {
            pending.keep(target, snapshot);
        }
    }

    public void safetyCopy(UUID target, byte[] currentContents, Instant now) {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(currentContents, "currentContents");
        Objects.requireNonNull(now, "now");
        safetyCapture.capture(target, SnapshotCause.RESTORE, currentContents, now);
    }
}
