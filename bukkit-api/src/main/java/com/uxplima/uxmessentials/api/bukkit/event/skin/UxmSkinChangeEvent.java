package com.uxplima.uxmessentials.api.bukkit.event.skin;

import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmSkinChangeEvent extends UxmPlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String sourceType;
    private final String sourceValue;
    private final boolean cleared;

    public UxmSkinChangeEvent(
            UUID playerId, String playerName, String sourceType, String sourceValue, boolean cleared) {
        super(playerId, playerName);
        this.sourceType = sourceType;
        this.sourceValue = sourceValue;
        this.cleared = cleared;
    }

    public String getSourceType() {
        return sourceType;
    }

    public String getSourceValue() {
        return sourceValue;
    }

    public boolean isCleared() {
        return cleared;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
