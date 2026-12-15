package com.uxplima.uxmessentials.poses.adapter.outbound;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.poses.application.port.Snores;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitSnores implements Snores {

    private final Server server;
    private final Scheduler scheduler;
    private final Logger log;
    private final String soundKey;
    private final float volume;
    private final float pitch;
    private final Set<UUID> snoring = ConcurrentHashMap.newKeySet();
    private final AutoCloseable task;

    public BukkitSnores(
            Server server,
            Scheduler scheduler,
            Logger log,
            String soundKey,
            float volume,
            float pitch,
            int intervalTicks) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.soundKey = Objects.requireNonNull(soundKey, "soundKey");
        this.volume = volume;
        this.pitch = pitch;
        Duration period = Duration.ofMillis(Math.max(1L, intervalTicks) * 50L);
        this.task = scheduler.repeatGlobal(this::tick, period, period);
    }

    @Override
    public void startSnoring(PlayerRef who) {
        snoring.add(Objects.requireNonNull(who, "who").uuid());
    }

    @Override
    public void stopSnoring(PlayerRef who) {
        snoring.remove(Objects.requireNonNull(who, "who").uuid());
    }

    public boolean isSnoring(UUID id) {
        return snoring.contains(Objects.requireNonNull(id, "id"));
    }

    public void tick() {
        for (UUID id : snoring) {
            scheduler.onEntity(new PlayerRef(id, id.toString()), () -> snore(id));
        }
    }

    public void shutdown() {
        try {
            task.close();
        } catch (Exception failure) {
            log.error("failed to cancel the poses snore task", failure);
        }
        snoring.clear();
    }

    private void snore(UUID id) {
        Player player = server.getPlayer(id);
        if (player == null) {
            snoring.remove(id);
            return;
        }
        Location at = Objects.requireNonNull(player.getLocation(), "snorer location");
        player.playSound(at, soundKey, SoundCategory.PLAYERS, volume, pitch);
    }
}
