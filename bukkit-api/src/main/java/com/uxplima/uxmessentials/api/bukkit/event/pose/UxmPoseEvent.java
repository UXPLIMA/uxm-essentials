package com.uxplima.uxmessentials.api.bukkit.event.pose;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import com.uxplima.uxmessentials.api.view.UxmLocation;
import com.uxplima.uxmessentials.api.view.UxmPoseType;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmPoseEvent extends UxmPlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final boolean started;
    private final UxmPoseType type;
    private final UxmLocation returnLocation;
    private final Optional<UUID> targetId;
    private final Instant startedAt;

    public UxmPoseEvent(
            UUID playerId,
            String playerName,
            boolean started,
            UxmPoseType type,
            UxmLocation returnLocation,
            Optional<UUID> targetId,
            Instant startedAt) {
        super(playerId, playerName);
        this.started = started;
        this.type = Objects.requireNonNull(type, "type");
        this.returnLocation = Objects.requireNonNull(returnLocation, "returnLocation");
        this.targetId = Objects.requireNonNull(targetId, "targetId");
        this.startedAt = Objects.requireNonNull(startedAt, "startedAt");
    }

    public boolean isStarted() {
        return started;
    }

    public UxmPoseType getType() {
        return type;
    }

    public UxmLocation getReturnLocation() {
        return returnLocation;
    }

    public Optional<UUID> getTargetId() {
        return targetId;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
