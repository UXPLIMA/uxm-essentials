package com.uxplima.uxmessentials.api.bukkit.event.security;

import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmVerificationPassEvent extends UxmPlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    public UxmVerificationPassEvent(UUID playerId, String playerName) {
        super(playerId, playerName);
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
