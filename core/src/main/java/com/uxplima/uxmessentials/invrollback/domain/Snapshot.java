package com.uxplima.uxmessentials.invrollback.domain;

import java.time.Instant;
import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;

public final class Snapshot {

    private final SnapshotId id;
    private final UUID owner;
    private final SnapshotCause cause;
    private final Instant createdAt;
    private final byte[] contents;

    private Snapshot(SnapshotId id, UUID owner, SnapshotCause cause, Instant createdAt, byte[] contents) {
        this.id = Objects.requireNonNull(id, "id");
        this.owner = Objects.requireNonNull(owner, "owner");
        this.cause = Objects.requireNonNull(cause, "cause");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.contents = Objects.requireNonNull(contents, "contents").clone();
    }

    public static Snapshot capture(UUID owner, SnapshotCause cause, Instant createdAt, byte[] contents) {
        return new Snapshot(SnapshotId.random(), owner, cause, createdAt, contents);
    }

    public static Snapshot of(SnapshotId id, UUID owner, SnapshotCause cause, Instant createdAt, byte[] contents) {
        return new Snapshot(id, owner, cause, createdAt, contents);
    }

    public SnapshotId id() {
        return id;
    }

    public UUID owner() {
        return owner;
    }

    public SnapshotCause cause() {
        return cause;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public byte[] contents() {
        return contents.clone();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Snapshot snapshot
                && id.equals(snapshot.id)
                && owner.equals(snapshot.owner)
                && cause == snapshot.cause
                && createdAt.equals(snapshot.createdAt)
                && Arrays.equals(contents, snapshot.contents);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, owner, cause, createdAt, Arrays.hashCode(contents));
    }

    @Override
    public String toString() {
        return "Snapshot[id=" + id + ", owner=" + owner + ", cause=" + cause + ", createdAt=" + createdAt
                + ", contents=" + contents.length + " bytes]";
    }
}
