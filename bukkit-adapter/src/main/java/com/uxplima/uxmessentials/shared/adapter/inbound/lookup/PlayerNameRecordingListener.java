package com.uxplima.uxmessentials.shared.adapter.inbound.lookup;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;

import com.uxplima.uxmessentials.shared.application.port.PlayerNameIndex;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerNameRecordingListener implements Listener {

    private final PlayerNameIndex index;

    public PlayerNameRecordingListener(PlayerNameIndex index) {
        this.index = Objects.requireNonNull(index, "index");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            index.joining(event.getUniqueId(), event.getName());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        index.record(event.getPlayer().getUniqueId(), event.getPlayer().getName());
    }
}
