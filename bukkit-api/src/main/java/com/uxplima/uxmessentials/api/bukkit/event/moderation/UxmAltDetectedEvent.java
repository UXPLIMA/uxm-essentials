package com.uxplima.uxmessentials.api.bukkit.event.moderation;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmAltDetectedEvent extends UxmEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID playerId;
    private final String ip;
    private final List<UUID> matched;
    private final boolean kicked;

    public UxmAltDetectedEvent(UUID playerId, String ip, List<UUID> matched, boolean kicked) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.ip = Objects.requireNonNull(ip, "ip");
        this.matched = List.copyOf(Objects.requireNonNull(matched, "matched"));
        this.kicked = kicked;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public String getIp() {
        return ip;
    }

    public List<UUID> getMatched() {
        return matched;
    }

    public boolean isKicked() {
        return kicked;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
