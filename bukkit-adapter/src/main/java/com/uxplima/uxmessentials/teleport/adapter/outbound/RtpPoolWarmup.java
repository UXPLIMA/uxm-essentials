package com.uxplima.uxmessentials.teleport.adapter.outbound;

import java.util.Objects;
import java.util.function.BooleanSupplier;

import org.bukkit.Server;
import org.bukkit.World;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.RtpPoolPrewarm;
import com.uxplima.uxmessentials.teleport.application.port.RtpPoolStore;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RtpPoolWarmup {

    private final RtpPoolStore store;
    private final RtpPoolPrewarm prewarm;
    private final PrewarmedSafeLocationQueue queue;
    private final Server server;
    private final Scheduler scheduler;
    private final RtpPoolSettings settings;
    private final int prewarmLimit;
    private final Logger log;
    private final BooleanSupplier running;

    public RtpPoolWarmup(
            RtpPoolStore store,
            RtpPoolPrewarm prewarm,
            PrewarmedSafeLocationQueue queue,
            Server server,
            Scheduler scheduler,
            RtpPoolSettings settings,
            int prewarmLimit,
            Logger log,
            BooleanSupplier running) {
        this.store = Objects.requireNonNull(store, "store");
        this.prewarm = Objects.requireNonNull(prewarm, "prewarm");
        this.queue = Objects.requireNonNull(queue, "queue");
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.prewarmLimit = prewarmLimit;
        this.log = Objects.requireNonNull(log, "log");
        this.running = Objects.requireNonNull(running, "running");
    }

    public void start() {
        if (!running.getAsBoolean()) {
            return;
        }
        scheduler.async(this::sweepStale);
        for (World world : server.getWorlds()) {
            if (settings.prewarmRequiresPlayers() && world.getPlayers().isEmpty()) {
                continue;
            }
            queue.prewarm(prewarm, new WorldRef(world.getUID(), world.getName()), prewarmLimit);
        }
    }

    private void sweepStale() {
        try {
            int removed = store.deleteStale(settings.staleAfter());
            if (removed > 0) {
                log.debug("rtp pool swept {} stale columns on enable", removed);
            }
        } catch (RuntimeException failure) {
            log.warn("rtp pool stale sweep failed: {}", String.valueOf(failure.getMessage()));
        }
    }
}
