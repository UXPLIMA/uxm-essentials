package com.uxplima.uxmessentials.scoreboard.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import com.uxplima.uxmessentials.scoreboard.adapter.outbound.ScoreboardOwnership;
import com.uxplima.uxmessentials.scoreboard.adapter.outbound.ScoreboardRenderer;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ScoreboardConnectionListener implements Listener {

    private final ScoreboardRenderer renderer;
    private final Scheduler scheduler;
    private final java.util.Optional<ScoreboardOwnership> ownership;

    public ScoreboardConnectionListener(ScoreboardRenderer renderer, Scheduler scheduler) {
        this(renderer, scheduler, null);
    }

    public ScoreboardConnectionListener(
            ScoreboardRenderer renderer,
            Scheduler scheduler,
            @org.jspecify.annotations.Nullable ScoreboardOwnership ownership) {
        this.renderer = Objects.requireNonNull(renderer, "renderer");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.ownership = java.util.Optional.ofNullable(ownership);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        ownership.ifPresent(value -> value.inject(player));
        renderer.renderFor(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        ownership.ifPresent(value -> value.eject(player));
        renderer.forget(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        rerender(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent event) {
        rerender(event.getPlayer());
    }

    private void rerender(Player player) {
        PlayerRef who = BukkitRefs.toRef(player);
        scheduler.onEntity(who, () -> {
            Player live = Bukkit.getPlayer(who.uuid());
            if (live != null) {
                renderer.renderFor(live);
            }
        });
    }
}
