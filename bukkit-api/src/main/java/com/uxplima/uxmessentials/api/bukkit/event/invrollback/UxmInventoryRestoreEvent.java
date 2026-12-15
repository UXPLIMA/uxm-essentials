package com.uxplima.uxmessentials.api.bukkit.event.invrollback;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import com.uxplima.uxmessentials.api.view.UxmSnapshotCause;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmInventoryRestoreEvent extends UxmPlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID snapshotId;
    private final UxmSnapshotCause cause;
    private final Instant takenAt;

    public UxmInventoryRestoreEvent(
            UUID playerId, String playerName, UUID snapshotId, UxmSnapshotCause cause, Instant takenAt) {
        super(playerId, playerName);
        this.snapshotId = Objects.requireNonNull(snapshotId, "snapshotId");
        this.cause = Objects.requireNonNull(cause, "cause");
        this.takenAt = Objects.requireNonNull(takenAt, "takenAt");
    }

    public UUID getSnapshotId() {
        return snapshotId;
    }

    public UxmSnapshotCause getCause() {
        return cause;
    }

    public Instant getTakenAt() {
        return takenAt;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
