package com.uxplima.uxmessentials.shared.adapter.outbound.teleport;

import java.util.Objects;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.shared.adapter.outbound.BukkitRefs;
import com.uxplima.uxmessentials.shared.application.port.DirectTeleporter;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitDirectTeleporter implements DirectTeleporter {

    private final Scheduler scheduler;
    private final Logger log;

    public BukkitDirectTeleporter(Scheduler scheduler, Logger log) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public void teleport(PlayerRef who, Position destination) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(destination, "destination");
        scheduler.onEntity(who, () -> hop(who, destination));
    }

    private void hop(PlayerRef who, Position destination) {
        Player player = Bukkit.getPlayer(who.uuid());
        if (player == null || !player.isOnline()) {
            return;
        }
        World world = Bukkit.getWorld(destination.world().uid());
        if (world == null) {
            log.warn(
                    "teleport destination world {} is not loaded for {}",
                    destination.world().name(),
                    who.name());
            return;
        }
        Location to = BukkitRefs.toLocation(world, destination);
        var ignored = player.teleportAsync(to);
    }
}
