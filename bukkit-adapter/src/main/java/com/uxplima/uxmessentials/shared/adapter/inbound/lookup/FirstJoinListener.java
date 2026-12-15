package com.uxplima.uxmessentials.shared.adapter.inbound.lookup;

import java.util.Objects;
import java.util.UUID;
import java.util.function.Predicate;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import com.uxplima.uxmessentials.shared.application.FirstJoins;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FirstJoinListener implements Listener {

    private final FirstJoins firstJoins;
    private final boolean networked;
    private final Predicate<UUID> online;

    public FirstJoinListener(FirstJoins firstJoins, boolean networked, Predicate<UUID> online) {
        this.firstJoins = Objects.requireNonNull(firstJoins, "firstJoins");
        this.networked = networked;
        this.online = Objects.requireNonNull(online, "online");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (networked && event.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            firstJoins.loggingIn(event.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        firstJoins.forget(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onConnectionClose(PlayerConnectionCloseEvent event) {
        if (!online.test(event.getPlayerUniqueId())) {
            firstJoins.forget(event.getPlayerUniqueId());
        }
    }
}
