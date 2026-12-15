package com.uxplima.uxmessentials.shared.adapter.inbound.settings;

import java.util.Collection;
import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.settings.SettingsSessions;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HeldSettingsListener implements Listener {

    private final SettingsSessions sessions;
    private final PlayerLookup players;

    public HeldSettingsListener(SettingsSessions sessions, PlayerLookup players) {
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.players = Objects.requireNonNull(players, "players");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            sessions.loggingIn(event.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        sessions.joined(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        sessions.quit(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onConnectionClose(PlayerConnectionCloseEvent event) {
        sessions.closed(event.getPlayerUniqueId(), players.isOnline(event.getPlayerUniqueId()));
    }

    public void adoptOnline(Collection<? extends Player> online) {
        for (Player player : online) {
            sessions.adopt(player.getUniqueId());
        }
    }
}
