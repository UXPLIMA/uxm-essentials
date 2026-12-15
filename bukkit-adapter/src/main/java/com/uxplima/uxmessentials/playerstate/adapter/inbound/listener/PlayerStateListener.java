package com.uxplima.uxmessentials.playerstate.adapter.inbound.listener;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

import com.uxplima.uxmessentials.playerstate.application.port.PlayerStateStore;
import com.uxplima.uxmessentials.playerstate.application.port.StateReconciler;
import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.adapter.outbound.team.PlayerTeamCoordinator;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerStateListener implements Listener {

    private final PlayerStateStore store;
    private final StateReconciler reconciler;
    private final PlayerTeamCoordinator teams;

    public PlayerStateListener(PlayerStateStore store, StateReconciler reconciler, PlayerTeamCoordinator teams) {
        this.store = Objects.requireNonNull(store, "store");
        this.reconciler = Objects.requireNonNull(reconciler, "reconciler");
        this.teams = Objects.requireNonNull(teams, "teams");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        teams.clear(event.getPlayer());
        reapply(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onRespawn(PlayerRespawnEvent event) {
        reapply(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        store.forget(BukkitRefs.toRef(event.getPlayer()));
        teams.clear(event.getPlayer());
    }

    private void reapply(Player player) {
        PlayerRef ref = BukkitRefs.toRef(player);
        reconciler.reconcile(ref, store.current(ref));
    }
}
