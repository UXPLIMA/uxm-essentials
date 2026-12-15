package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SharedCacheRefresh {

    private final RemoteSyncRegistry registry;
    private final Scheduler scheduler;
    private final Logger log;
    private final boolean refreshOnReachable;
    private final Duration every;
    private final AtomicInteger online;
    private final AtomicBoolean reloading = new AtomicBoolean();
    private final AtomicBoolean requested = new AtomicBoolean();
    private volatile boolean running;

    private SharedCacheRefresh(
            RemoteSyncRegistry registry,
            Scheduler scheduler,
            Logger log,
            boolean refreshOnReachable,
            Duration every,
            int onlineNow) {
        this.registry = registry;
        this.scheduler = scheduler;
        this.log = log;
        this.refreshOnReachable = refreshOnReachable;
        this.every = every;
        this.online = new AtomicInteger(Math.max(0, onlineNow));
    }

    public static SharedCacheRefresh wire(
            NetworkConfig network, RemoteSyncRegistry registry, Scheduler scheduler, Logger log, int onlineNow) {
        Objects.requireNonNull(network, "network");
        Objects.requireNonNull(registry, "registry");
        Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(log, "log");
        if (!network.enabled()) {
            return new SharedCacheRefresh(registry, scheduler, log, false, Duration.ZERO, onlineNow);
        }
        return new SharedCacheRefresh(
                registry, scheduler, log, network.relaysThroughProxy(), network.cacheRefreshInterval(), onlineNow);
    }

    public void playerJoined() {
        if (online.incrementAndGet() == 1 && refreshOnReachable) {
            registry.dropPlayerCaches(this::reportFailure);
            requestReload();
        }
    }

    public void playerLeft() {
        online.updateAndGet(count -> Math.max(0, count - 1));
    }

    public void start() {
        if (every.isZero()) {
            return;
        }
        running = true;
        scheduleNext();
    }

    public void stop() {
        running = false;
    }

    private void scheduleNext() {
        if (!running) {
            return;
        }
        scheduler.asyncAfter(every, this::tick);
    }

    private void tick() {
        if (!running) {
            return;
        }
        requestReload();
        scheduleNext();
    }

    private void requestReload() {
        requested.set(true);
        if (reloading.compareAndSet(false, true)) {
            scheduler.async(this::drain);
        }
    }

    private void drain() {
        try {
            while (requested.getAndSet(false)) {
                registry.resync(this::reportFailure);
            }
        } finally {
            reloading.set(false);
        }
        if (requested.get() && reloading.compareAndSet(false, true)) {
            scheduler.async(this::drain);
        }
    }

    private void reportFailure(RuntimeException failure) {
        log.error("a shared cache could not be reloaded from the database", failure);
    }
}
