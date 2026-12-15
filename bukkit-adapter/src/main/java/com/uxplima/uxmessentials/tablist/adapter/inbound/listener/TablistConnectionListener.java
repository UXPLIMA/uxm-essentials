package com.uxplima.uxmessentials.tablist.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.uxmessentials.tablist.adapter.outbound.TablistRenderer;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class TablistConnectionListener implements Listener {

    private final TablistRenderer renderer;

    public TablistConnectionListener(TablistRenderer renderer) {
        this.renderer = Objects.requireNonNull(renderer, "renderer");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        renderer.renderFor(player);
        renderer.repaintSkinsFor(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        renderer.forget(player);
    }
}
