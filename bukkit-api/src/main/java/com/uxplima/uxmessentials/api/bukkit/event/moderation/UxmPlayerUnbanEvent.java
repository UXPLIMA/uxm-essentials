package com.uxplima.uxmessentials.api.bukkit.event.moderation;

import java.time.Instant;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import org.jspecify.annotations.NullMarked;

/**
 * A player's ban was lifted, by {@code /unban} or a staff rollback. A timed ban that runs out by itself raises nothing;
 * {@link UxmPlayerTempbanEvent#getUntil()} already said when it would.
 *
 * <p>Fired on the backend where the ban was lifted. The ban itself is stored once for the whole network, so a plugin
 * on another backend reads the change through {@code UxmModerationQuery.ban} rather than an event.
 */
@NullMarked
public final class UxmPlayerUnbanEvent extends UxmModerationEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    public UxmPlayerUnbanEvent(UUID targetId, String targetName, Instant at) {
        super(targetId, targetName, at);
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
