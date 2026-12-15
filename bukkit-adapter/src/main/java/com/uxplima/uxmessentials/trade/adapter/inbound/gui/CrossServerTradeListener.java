package com.uxplima.uxmessentials.trade.adapter.inbound.gui;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CrossServerTradeListener implements Listener {

    private final CrossServerTradeView view;

    public CrossServerTradeListener(CrossServerTradeView view) {
        this.view = Objects.requireNonNull(view, "view");
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onQuit(PlayerQuitEvent event) {
        view.onQuit(event.getPlayer());
    }
}
