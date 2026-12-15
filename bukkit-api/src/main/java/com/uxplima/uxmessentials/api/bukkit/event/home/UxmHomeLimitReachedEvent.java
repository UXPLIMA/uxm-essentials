package com.uxplima.uxmessentials.api.bukkit.event.home;

import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmHomeLimitReachedEvent extends UxmPlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final int currentCount;
    private final int limit;

    public UxmHomeLimitReachedEvent(UUID ownerId, String ownerName, int currentCount, int limit) {
        super(ownerId, ownerName);
        this.currentCount = currentCount;
        this.limit = limit;
    }

    public int getCurrentCount() {
        return currentCount;
    }

    public int getLimit() {
        return limit;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
