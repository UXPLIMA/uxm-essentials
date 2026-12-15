package com.uxplima.uxmessentials.ranks.adapter.inbound.listener;

import java.time.Duration;
import java.util.Collection;
import java.util.Objects;
import java.util.UUID;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import com.uxplima.uxmessentials.ranks.application.CachedPlayerRankRepository;
import com.uxplima.uxmessentials.ranks.application.RankActions;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RankCacheListener implements Listener {

    private static final Duration PRELOGIN_WAIT = Duration.ofMillis(1500);

    private final CachedPlayerRankRepository cache;
    private final RankActions actions;
    private final PlayerLookup players;

    public RankCacheListener(CachedPlayerRankRepository cache, RankActions actions, PlayerLookup players) {
        this.cache = Objects.requireNonNull(cache, "cache");
        this.actions = Objects.requireNonNull(actions, "actions");
        this.players = Objects.requireNonNull(players, "players");
    }

    public void loadOnline(Collection<? extends Player> players) {
        for (Player player : players) {
            cache.join(player.getUniqueId());
            actions.joined(BukkitRefs.toRef(player));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() == AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            cache.preload(event.getUniqueId(), PRELOGIN_WAIT);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        cache.join(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoined(PlayerJoinEvent event) {
        actions.joined(BukkitRefs.toRef(event.getPlayer()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        cache.quit(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onConnectionClose(PlayerConnectionCloseEvent event) {
        UUID playerId = event.getPlayerUniqueId();
        if (!players.isOnline(playerId)) {
            cache.quit(playerId);
        }
    }
}
