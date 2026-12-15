package com.uxplima.uxmessentials.api.bukkit.event.teleport;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.bukkit.event.UxmPlayerCancellableEvent;
import com.uxplima.uxmessentials.api.view.UxmLocation;
import com.uxplima.uxmessentials.api.view.UxmTeleportKind;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmPlayerPreTeleportEvent extends UxmPlayerCancellableEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UxmTeleportKind kind;
    private final UxmLocation destination;

    public UxmPlayerPreTeleportEvent(UUID playerId, String playerName, UxmTeleportKind kind, UxmLocation destination) {
        super(playerId, playerName);
        this.kind = Objects.requireNonNull(kind, "kind");
        this.destination = Objects.requireNonNull(destination, "destination");
    }

    public UxmTeleportKind getKind() {
        return kind;
    }

    public UxmLocation getDestination() {
        return destination;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
