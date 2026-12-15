package com.uxplima.uxmessentials.api.bukkit.event.security;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmSecurityLockoutEvent extends UxmPlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Duration lockout;
    private final boolean banned;

    public UxmSecurityLockoutEvent(UUID playerId, String playerName, Duration lockout, boolean banned) {
        super(playerId, playerName);
        this.lockout = Objects.requireNonNull(lockout, "lockout");
        this.banned = banned;
    }

    public Duration getLockout() {
        return lockout;
    }

    public boolean isBanned() {
        return banned;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
