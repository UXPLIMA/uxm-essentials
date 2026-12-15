package com.uxplima.uxmessentials.invrollback.domain.event;

import java.time.Instant;
import java.util.Objects;

import com.uxplima.uxmessentials.invrollback.domain.SnapshotCause;
import com.uxplima.uxmessentials.invrollback.domain.SnapshotId;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public record SnapshotRestored(PlayerRef target, SnapshotId snapshot, SnapshotCause cause, Instant takenAt)
        implements InvrollbackEvent {

    public SnapshotRestored {
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(snapshot, "snapshot");
        Objects.requireNonNull(cause, "cause");
        Objects.requireNonNull(takenAt, "takenAt");
    }
}
