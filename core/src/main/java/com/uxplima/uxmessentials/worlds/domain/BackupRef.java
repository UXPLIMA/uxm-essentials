package com.uxplima.uxmessentials.worlds.domain;

import java.time.Instant;
import java.util.Objects;

public record BackupRef(BackupId id, Instant createdAt, long sizeBytes) {
    public BackupRef {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(createdAt, "createdAt");
        if (sizeBytes < 0) {
            throw new IllegalArgumentException("sizeBytes must not be negative: " + sizeBytes);
        }
    }
}
