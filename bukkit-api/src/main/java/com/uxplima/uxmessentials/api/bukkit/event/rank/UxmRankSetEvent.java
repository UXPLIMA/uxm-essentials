package com.uxplima.uxmessentials.api.bukkit.event.rank;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class UxmRankSetEvent extends UxmPlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final @Nullable String previousRank;
    private final String rank;

    public UxmRankSetEvent(UUID playerId, String playerName, @Nullable String previousRank, String rank) {
        super(playerId, playerName);
        this.previousRank = previousRank;
        this.rank = Objects.requireNonNull(rank, "rank");
    }

    public Optional<String> getPreviousRank() {
        return Optional.ofNullable(previousRank);
    }

    public String getRank() {
        return rank;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
