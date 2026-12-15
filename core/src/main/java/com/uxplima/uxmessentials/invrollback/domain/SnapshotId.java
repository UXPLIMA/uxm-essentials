package com.uxplima.uxmessentials.invrollback.domain;

import java.util.Objects;
import java.util.UUID;

public record SnapshotId(UUID value) {

    public SnapshotId {
        Objects.requireNonNull(value, "value");
    }

    public static SnapshotId random() {
        return new SnapshotId(UUID.randomUUID());
    }

    public static SnapshotId of(UUID value) {
        return new SnapshotId(value);
    }

    public static SnapshotId parse(String text) {
        Objects.requireNonNull(text, "text");
        return new SnapshotId(UUID.fromString(text));
    }

    public String asText() {
        return value.toString();
    }
}
