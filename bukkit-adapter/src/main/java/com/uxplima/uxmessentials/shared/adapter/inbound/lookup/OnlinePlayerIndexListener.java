package com.uxplima.uxmessentials.shared.adapter.inbound.lookup;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.lookup.OnlinePlayerIndex;
import org.jspecify.annotations.NullMarked;

@SuppressWarnings("deprecation")
@NullMarked
public final class OnlinePlayerIndexListener implements Listener {

    private final OnlinePlayerIndex index;
    private final Map<UUID, Player> joining = new ConcurrentHashMap<>();

    public OnlinePlayerIndexListener(OnlinePlayerIndex index) {
        this.index = Objects.requireNonNull(index, "index");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onLogin(PlayerLoginEvent event) {
        if (event.getResult() != PlayerLoginEvent.Result.ALLOWED) {
            return;
        }
        Player player = event.getPlayer();
        joining.put(player.getUniqueId(), player);
        index.joined(BukkitRefs.toRef(player), player);
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        joining.remove(player.getUniqueId(), player);
        index.joined(BukkitRefs.toRef(player), player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        joining.remove(event.getPlayer().getUniqueId(), event.getPlayer());
        index.left(event.getPlayer().getUniqueId(), event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onClose(PlayerConnectionCloseEvent event) {
        UUID account = event.getPlayerUniqueId();
        Player pending = joining.get(account);
        if (pending != null && !pending.isConnected() && joining.remove(account, pending)) {
            index.left(account, pending);
        }
    }
}
