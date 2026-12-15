package com.uxplima.uxmessentials.api.bukkit.event.teleport;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.HandlerList;

import com.uxplima.uxmessentials.api.view.UxmLocation;
import com.uxplima.uxmessentials.api.view.UxmTeleportKind;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UxmPlayerTeleportEvent extends UxmTeleportEvent {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UxmTeleportKind kind;
    private final UxmLocation from;
    private final UxmLocation to;

    public UxmPlayerTeleportEvent(
            UUID playerId, String playerName, UxmTeleportKind kind, UxmLocation from, UxmLocation to) {
        super(playerId, playerName);
        this.kind = Objects.requireNonNull(kind, "kind");
        this.from = Objects.requireNonNull(from, "from");
        this.to = Objects.requireNonNull(to, "to");
    }

    public UxmTeleportKind getKind() {
        return kind;
    }

    public UxmLocation getFrom() {
        return from;
    }

    public UxmLocation getTo() {
        return to;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
