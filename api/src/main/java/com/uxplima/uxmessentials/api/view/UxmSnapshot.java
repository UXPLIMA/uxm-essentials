package com.uxplima.uxmessentials.api.view;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record UxmSnapshot(UUID id, UUID ownerId, UxmSnapshotCause cause, Instant takenAt) {

    public UxmSnapshot {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(cause, "cause");
        Objects.requireNonNull(takenAt, "takenAt");
    }
}
