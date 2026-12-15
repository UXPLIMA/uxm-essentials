package com.uxplima.uxmessentials.api.bukkit.event.teleport;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public abstract class UxmTeleportRequestEvent extends UxmTeleportEvent {

    private final UUID requestId;
    private final UUID targetId;
    private final String targetName;

    protected UxmTeleportRequestEvent(
            UUID requestId, UUID requesterId, String requesterName, UUID targetId, String targetName) {
        super(requesterId, requesterName);
        this.requestId = Objects.requireNonNull(requestId, "requestId");
        this.targetId = Objects.requireNonNull(targetId, "targetId");
        this.targetName = Objects.requireNonNull(targetName, "targetName");
    }

    public UUID getRequestId() {
        return requestId;
    }

    public UUID getRequesterId() {
        return getPlayerId();
    }

    public String getRequesterName() {
        return getPlayerName();
    }

    public UUID getTargetId() {
        return targetId;
    }

    public String getTargetName() {
        return targetName;
    }

    public @Nullable Player getTarget() {
        return Bukkit.getPlayer(targetId);
    }
}
