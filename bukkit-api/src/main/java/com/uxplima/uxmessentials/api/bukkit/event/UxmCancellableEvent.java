package com.uxplima.uxmessentials.api.bukkit.event;

import org.bukkit.Bukkit;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;

import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class UxmCancellableEvent extends Event implements Cancellable {

    private boolean cancelled;

    protected UxmCancellableEvent() {
        super(!Bukkit.isPrimaryThread());
    }

    @Override
    public final boolean isCancelled() {
        return cancelled;
    }

    @Override
    public final void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }
}
