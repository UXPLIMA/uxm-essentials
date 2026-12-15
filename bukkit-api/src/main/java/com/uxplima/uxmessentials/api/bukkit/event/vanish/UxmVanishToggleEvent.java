package com.uxplima.uxmessentials.api.bukkit.event.vanish;

import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmVanishToggleEvent extends UxmPlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final boolean vanished;
    private final int level;

    public UxmVanishToggleEvent(UUID playerId, String playerName, boolean vanished, int level) {
        super(playerId, playerName);
        this.vanished = vanished;
        this.level = level;
    }

    public boolean isVanished() {
        return vanished;
    }

    public int getLevel() {
        return level;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
