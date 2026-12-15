package com.uxplima.uxmessentials.shared.adapter.inbound.gui;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HubTrailListener implements Listener {
    private final HubTrail trail;

    public HubTrailListener(HubTrail trail) {
        this.trail = Objects.requireNonNull(trail, "trail");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent event) {
        trail.clear(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player) || keepsFlow(event.getReason())) {
            return;
        }
        trail.clear(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        trail.clear(event.getPlayer().getUniqueId());
    }

    static boolean keepsFlow(InventoryCloseEvent.Reason reason) {
        return reason == InventoryCloseEvent.Reason.OPEN_NEW || reason == InventoryCloseEvent.Reason.PLUGIN;
    }
}
