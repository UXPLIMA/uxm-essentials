package com.uxplima.uxmessentials.api.bukkit.event.teleport;

import java.util.UUID;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerEvent;
import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class UxmTeleportEvent extends UxmPlayerEvent {

    protected UxmTeleportEvent(UUID playerId, String playerName) {
        super(playerId, playerName);
    }
}
