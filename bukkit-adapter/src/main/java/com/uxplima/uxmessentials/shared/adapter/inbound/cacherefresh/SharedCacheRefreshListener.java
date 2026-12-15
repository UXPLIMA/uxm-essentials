package com.uxplima.uxmessentials.shared.adapter.inbound.cacherefresh;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.uxmessentials.shared.adapter.outbound.bus.SharedCacheRefresh;

public final class SharedCacheRefreshListener implements Listener {

    private final SharedCacheRefresh refresh;

    public SharedCacheRefreshListener(SharedCacheRefresh refresh) {
        this.refresh = Objects.requireNonNull(refresh, "refresh");
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        refresh.playerJoined();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        refresh.playerLeft();
    }
}
