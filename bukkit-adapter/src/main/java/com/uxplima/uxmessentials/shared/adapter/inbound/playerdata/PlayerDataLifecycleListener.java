package com.uxplima.uxmessentials.shared.adapter.inbound.playerdata;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.uxmessentials.shared.adapter.outbound.playerdata.CachingPlayerDataStore;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;

public final class PlayerDataLifecycleListener implements Listener {

    private final CachingPlayerDataStore store;
    private final Scheduler scheduler;

    public PlayerDataLifecycleListener(CachingPlayerDataStore store, Scheduler scheduler) {
        this.store = Objects.requireNonNull(store, "store");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        UUID player = event.getPlayer().getUniqueId();
        scheduler.async(() -> store.load(player));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        store.evict(event.getPlayer().getUniqueId());
    }
}
