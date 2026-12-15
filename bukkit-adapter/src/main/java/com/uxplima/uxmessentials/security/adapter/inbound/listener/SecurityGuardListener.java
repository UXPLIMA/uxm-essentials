package com.uxplima.uxmessentials.security.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.uxmessentials.security.adapter.ClientBrandRegistry;
import com.uxplima.uxmessentials.security.adapter.ClientGuard;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SecurityGuardListener implements Listener {

    private final ClientGuard clientGuard;
    private final ClientBrandRegistry brands;

    public SecurityGuardListener(ClientGuard clientGuard, ClientBrandRegistry brands) {
        this.clientGuard = Objects.requireNonNull(clientGuard, "clientGuard");
        this.brands = Objects.requireNonNull(brands, "brands");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        clientGuard.onJoin(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        brands.clear(event.getPlayer().getUniqueId());
    }
}
