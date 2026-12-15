package com.uxplima.uxmessentials.shared.adapter.outbound.scheduler;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FoliaScheduler implements com.uxplima.uxmessentials.shared.application.port.Scheduler {

    private final Plugin plugin;

    public FoliaScheduler(Plugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    private boolean disabled() {
        return !plugin.isEnabled();
    }

    @Override
    public void onGlobal(Runnable task) {
        Objects.requireNonNull(task, "task");
        if (disabled()) {
            return;
        }
        Bukkit.getGlobalRegionScheduler().execute(plugin, task);
    }

    @Override
    public void onGlobal(Runnable task, Runnable retired) {
        Objects.requireNonNull(task, "task");
        Objects.requireNonNull(retired, "retired");
        if (disabled()) {
            retired.run();
            return;
        }
        Bukkit.getGlobalRegionScheduler().execute(plugin, task);
    }

    @Override
    public void onRegion(Position position, Runnable task) {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(task, "task");
        if (disabled()) {
            return;
        }
        World world = Bukkit.getWorld(position.world().uid());
        if (world == null) {
            return;
        }
        Bukkit.getRegionScheduler().execute(plugin, world, position.blockX() >> 4, position.blockZ() >> 4, task);
    }

    @Override
    public void onRegion(Position position, Runnable task, Runnable retired) {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(task, "task");
        Objects.requireNonNull(retired, "retired");
        World world = disabled() ? null : Bukkit.getWorld(position.world().uid());
        if (world == null) {
            retired.run();
            return;
        }
        Bukkit.getRegionScheduler().execute(plugin, world, position.blockX() >> 4, position.blockZ() >> 4, task);
    }

    @Override
    public void onEntity(PlayerRef player, Runnable task) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(task, "task");
        if (disabled()) {
            return;
        }
        if (player.isSystem()) {
            onGlobal(task);
            return;
        }
        Player bukkit = Bukkit.getPlayer(player.uuid());
        if (bukkit == null || !bukkit.isOnline()) {
            return;
        }
        bukkit.getScheduler().execute(plugin, task, null, 1L);
    }

    @Override
    public void onEntity(PlayerRef player, Runnable task, Runnable retired) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(task, "task");
        Objects.requireNonNull(retired, "retired");
        if (disabled()) {
            retired.run();
            return;
        }
        if (player.isSystem()) {
            onGlobal(task);
            return;
        }
        Player bukkit = Bukkit.getPlayer(player.uuid());
        if (bukkit == null || !bukkit.isOnline()) {
            retired.run();
            return;
        }
        if (!bukkit.getScheduler().execute(plugin, task, retired, 1L)) {
            retired.run();
        }
    }

    @Override
    public void laterEntity(PlayerRef player, Duration delay, Runnable task) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(delay, "delay");
        Objects.requireNonNull(task, "task");
        if (disabled()) {
            return;
        }
        if (player.isSystem()) {
            laterGlobal(delay, task);
            return;
        }
        Player bukkit = Bukkit.getPlayer(player.uuid());
        if (bukkit == null || !bukkit.isOnline()) {
            return;
        }
        bukkit.getScheduler().execute(plugin, task, null, Math.max(1L, delay.toMillis() / 50L));
    }

    @Override
    public boolean onGlobalThread() {
        return Bukkit.isGlobalTickThread();
    }

    @Override
    public boolean ownsEntity(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        Player bukkit = Bukkit.getPlayer(player.uuid());
        return bukkit != null && bukkit.isOnline() && Bukkit.isOwnedByCurrentRegion(bukkit);
    }

    @Override
    public void async(Runnable task) {
        Objects.requireNonNull(task, "task");
        Bukkit.getAsyncScheduler().runNow(plugin, ignored -> task.run());
    }

    @Override
    public void asyncAfter(Duration delay, Runnable task) {
        Objects.requireNonNull(delay, "delay");
        Objects.requireNonNull(task, "task");
        if (disabled()) {
            return;
        }
        long millis = Math.max(0L, delay.toMillis());
        Bukkit.getAsyncScheduler()
                .runDelayed(plugin, ignored -> task.run(), Math.max(1L, millis), TimeUnit.MILLISECONDS);
    }

    @Override
    public void laterGlobal(Duration delay, Runnable task) {
        Objects.requireNonNull(delay, "delay");
        Objects.requireNonNull(task, "task");
        if (disabled()) {
            return;
        }
        long ticks = Math.max(1L, delay.toMillis() / 50L);
        Bukkit.getGlobalRegionScheduler().runDelayed(plugin, ignored -> task.run(), ticks);
    }

    @Override
    public AutoCloseable repeatGlobal(Runnable task, Duration initialDelay, Duration period) {
        Objects.requireNonNull(task, "task");
        Objects.requireNonNull(initialDelay, "initialDelay");
        Objects.requireNonNull(period, "period");
        if (disabled()) {
            return () -> {};
        }
        long initTicks = Math.max(1L, initialDelay.toMillis() / 50L);
        long periodTicks = Math.max(1L, period.toMillis() / 50L);
        ScheduledTask handle =
                Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, ignored -> task.run(), initTicks, periodTicks);
        return handle::cancel;
    }
}
