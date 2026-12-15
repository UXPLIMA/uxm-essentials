package com.uxplima.uxmessentials.api.bukkit.event.warp;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.view.UxmLocation;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmWarpCreateEvent extends UxmWarpEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UxmLocation location;

    public UxmWarpCreateEvent(UUID ownerId, String ownerName, String warpName, UxmLocation location) {
        super(ownerId, ownerName, warpName);
        this.location = Objects.requireNonNull(location, "location");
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
