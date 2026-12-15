package com.uxplima.uxmessentials.api.bukkit.event.rank;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmRankUpEvent extends UxmPlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final String fromRank;
    private final String toRank;

    public UxmRankUpEvent(UUID playerId, String playerName, String fromRank, String toRank) {
        super(playerId, playerName);
        this.fromRank = Objects.requireNonNull(fromRank, "fromRank");
        this.toRank = Objects.requireNonNull(toRank, "toRank");
    }

    public String getFromRank() {
        return fromRank;
    }

    public String getToRank() {
        return toRank;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
