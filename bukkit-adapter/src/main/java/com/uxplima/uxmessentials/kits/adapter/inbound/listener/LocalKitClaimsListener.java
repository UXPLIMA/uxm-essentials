package com.uxplima.uxmessentials.kits.adapter.inbound.listener;

import java.util.Collection;
import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import com.uxplima.uxmessentials.kits.application.LocalKitClaims;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class LocalKitClaimsListener implements Listener {

    private final LocalKitClaims claims;

    public LocalKitClaimsListener(LocalKitClaims claims) {
        this.claims = Objects.requireNonNull(claims, "claims");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            claims.load(event.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        claims.joined(BukkitRefs.toRef(event.getPlayer()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onConnectionClose(PlayerConnectionCloseEvent event) {
        claims.forget(event.getPlayerUniqueId());
    }

    public void adoptOnline(Collection<? extends Player> online) {
        for (Player player : online) {
            claims.adopt(BukkitRefs.toRef(player));
        }
    }
}
