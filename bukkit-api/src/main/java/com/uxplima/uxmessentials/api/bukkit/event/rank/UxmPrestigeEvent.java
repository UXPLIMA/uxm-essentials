package com.uxplima.uxmessentials.api.bukkit.event.rank;

import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmPrestigeEvent extends UxmPlayerEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final int level;
    private final double rewardMultiplier;

    public UxmPrestigeEvent(UUID playerId, String playerName, int level, double rewardMultiplier) {
        super(playerId, playerName);
        this.level = level;
        this.rewardMultiplier = rewardMultiplier;
    }

    public int getLevel() {
        return level;
    }

    public double getRewardMultiplier() {
        return rewardMultiplier;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
