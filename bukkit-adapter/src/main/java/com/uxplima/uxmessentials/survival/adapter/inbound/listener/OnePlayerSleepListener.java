package com.uxplima.uxmessentials.survival.adapter.inbound.listener;

import java.util.Objects;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerBedEnterEvent;
import org.bukkit.event.player.PlayerBedLeaveEvent;

import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.survival.domain.SleepThreshold;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class OnePlayerSleepListener implements Listener {

    private static final long MORNING_TICKS = 1000L;

    private final SleepThreshold threshold;
    private final Scheduler scheduler;

    public OnePlayerSleepListener(SleepThreshold threshold, Scheduler scheduler) {
        this.threshold = Objects.requireNonNull(threshold, "threshold");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBedEnter(PlayerBedEnterEvent event) {
        if (!event.enterAction().canSleep().success()) {
            return;
        }
        Player player = event.getPlayer();
        World world = player.getWorld();
        UUID entering = player.getUniqueId();
        scheduler.onGlobal(() -> advanceIfEnoughSleeping(world, entering));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBedLeave(PlayerBedLeaveEvent event) {
        World world = event.getPlayer().getWorld();
        scheduler.onGlobal(() -> advanceIfEnoughSleeping(world, null));
    }

    void advanceIfEnoughSleeping(World world, @Nullable UUID enteringSleeper) {
        int eligible = 0;
        int sleepers = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (!player.getWorld().equals(world)
                    || player.getGameMode() == GameMode.SPECTATOR
                    || player.isSleepingIgnored()) {
                continue;
            }
            eligible++;
            if (player.isSleeping() || player.getUniqueId().equals(enteringSleeper)) {
                sleepers++;
            }
        }
        if (threshold.isMet(sleepers, eligible)) {
            world.setTime(MORNING_TICKS);
            world.setStorm(false);
            world.setThundering(false);
        }
    }
}
