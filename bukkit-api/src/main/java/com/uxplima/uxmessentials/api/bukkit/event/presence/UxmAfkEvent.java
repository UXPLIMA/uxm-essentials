package com.uxplima.uxmessentials.api.bukkit.event.presence;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmAfkEvent extends UxmPlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final boolean afk;
    private final Optional<String> reason;
    private final boolean automatic;
    private final Instant at;

    public UxmAfkEvent(
            UUID playerId, String playerName, boolean afk, Optional<String> reason, boolean automatic, Instant at) {
        super(playerId, playerName);
        this.afk = afk;
        this.reason = Objects.requireNonNull(reason, "reason");
        this.automatic = automatic;
        this.at = Objects.requireNonNull(at, "at");
    }

    public boolean isAfk() {
        return afk;
    }

    public Optional<String> getReason() {
        return reason;
    }

    public boolean isAutomatic() {
        return automatic;
    }

    public Instant getAt() {
        return at;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
