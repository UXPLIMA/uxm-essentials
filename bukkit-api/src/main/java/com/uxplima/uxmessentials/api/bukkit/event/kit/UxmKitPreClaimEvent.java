package com.uxplima.uxmessentials.api.bukkit.event.kit;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerCancellableEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmKitPreClaimEvent extends UxmPlayerCancellableEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String kitId;
    private final UUID actorId;
    private final String actorName;

    public UxmKitPreClaimEvent(UUID recipientId, String recipientName, String kitId, UUID actorId, String actorName) {
        super(recipientId, recipientName);
        this.kitId = Objects.requireNonNull(kitId, "kitId");
        this.actorId = Objects.requireNonNull(actorId, "actorId");
        this.actorName = Objects.requireNonNull(actorName, "actorName");
    }

    public String getKitId() {
        return kitId;
    }

    public UUID getActorId() {
        return actorId;
    }

    public String getActorName() {
        return actorName;
    }

    public boolean isSelfClaimed() {
        return actorId.equals(getPlayerId());
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
