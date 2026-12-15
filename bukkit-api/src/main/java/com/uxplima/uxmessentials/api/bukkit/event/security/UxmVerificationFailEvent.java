package com.uxplima.uxmessentials.api.bukkit.event.security;

import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmVerificationFailEvent extends UxmPlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final int remainingAttempts;

    public UxmVerificationFailEvent(UUID playerId, String playerName, int remainingAttempts) {
        super(playerId, playerName);
        this.remainingAttempts = remainingAttempts;
    }

    public int getRemainingAttempts() {
        return remainingAttempts;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
