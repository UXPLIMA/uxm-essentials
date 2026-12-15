package com.uxplima.uxmessentials.api.bukkit.event.playerwarp;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerCancellableEvent;
import com.uxplima.uxmessentials.api.view.UxmLocation;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmPlayerWarpPreCreateEvent extends UxmPlayerCancellableEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String warpName;
    private final UxmLocation location;

    public UxmPlayerWarpPreCreateEvent(UUID ownerId, String ownerName, String warpName, UxmLocation location) {
        super(ownerId, ownerName);
        this.warpName = Objects.requireNonNull(warpName, "warpName");
        this.location = Objects.requireNonNull(location, "location");
    }

    public String getWarpName() {
        return warpName;
    }

    public UxmLocation getLocation() {
        return location;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
