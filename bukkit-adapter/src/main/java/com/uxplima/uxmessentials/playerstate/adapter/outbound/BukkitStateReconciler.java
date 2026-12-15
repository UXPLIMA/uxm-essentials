package com.uxplima.uxmessentials.playerstate.adapter.outbound;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.playerstate.domain.GameModeRef;
import com.uxplima.uxmessentials.playerstate.domain.PlayerStateSnapshot;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitStateReconciler
        implements com.uxplima.uxmessentials.playerstate.application.port.StateReconciler {

    private final Scheduler scheduler;

    public BukkitStateReconciler(Scheduler scheduler) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public void reconcile(PlayerRef who, PlayerStateSnapshot snapshot) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(snapshot, "snapshot");
        scheduler.onEntity(who, () -> apply(who, snapshot));
    }

    private void apply(PlayerRef who, PlayerStateSnapshot snapshot) {
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null || !player.isOnline()) {
            return;
        }
        player.setInvulnerable(snapshot.god());
        applyFlight(player, snapshot.fly());
        snapshot.gameMode().ifPresent(mode -> applyGameMode(player, mode));
        player.setWalkSpeed(snapshot.walkSpeed().toWalkMultiplier());
        player.setFlySpeed(snapshot.flySpeed().toFlyMultiplier());
    }

    private static void applyFlight(Player player, boolean allowed) {
        player.setAllowFlight(allowed);
        if (!allowed && player.isFlying()) {
            player.setFlying(false);
        }
    }

    private static void applyGameMode(Player player, GameModeRef mode) {
        player.setGameMode(toBukkit(mode));
        if (mode.flies()) {
            player.setAllowFlight(true);
            player.setFlying(true);
        }
    }

    private static GameMode toBukkit(GameModeRef mode) {
        return switch (mode) {
            case SURVIVAL -> GameMode.SURVIVAL;
            case CREATIVE -> GameMode.CREATIVE;
            case ADVENTURE -> GameMode.ADVENTURE;
            case SPECTATOR -> GameMode.SPECTATOR;
        };
    }
}
