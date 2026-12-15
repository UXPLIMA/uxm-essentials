package com.uxplima.uxmessentials.api.bukkit.event.npc;

import java.util.Objects;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.view.UxmLocation;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmNpcMoveEvent extends UxmNpcEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UxmLocation location;

    public UxmNpcMoveEvent(String npcName, UxmLocation location) {
        super(npcName, null, null);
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
