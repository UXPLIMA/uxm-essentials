package com.uxplima.uxmessentials.api.bukkit.event.home;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.view.UxmLocation;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmHomePreRelocateEvent extends UxmHomePreEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UxmLocation location;

    public UxmHomePreRelocateEvent(UUID ownerId, String ownerName, int slot, UxmLocation location) {
        super(ownerId, ownerName, slot);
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
