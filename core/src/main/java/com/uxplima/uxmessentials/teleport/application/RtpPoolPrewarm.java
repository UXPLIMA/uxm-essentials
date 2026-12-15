package com.uxplima.uxmessentials.teleport.application;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.teleport.application.port.RtpPoolStore;
import com.uxplima.uxmessentials.teleport.domain.RtpColumn;
import com.uxplima.uxmessentials.teleport.domain.RtpSafeLocation;
import com.uxplima.uxmessentials.teleport.domain.SafeSearchArea;

public final class RtpPoolPrewarm {

    private final RtpPoolStore store;
    private final AsyncSafeLocationFinder finder;
    private final Scheduler scheduler;
    private final Logger log;
    private final Duration reprobeInterval;

    public RtpPoolPrewarm(
            RtpPoolStore store,
            AsyncSafeLocationFinder finder,
            Scheduler scheduler,
            Logger log,
            Duration reprobeInterval) {
        this.store = Objects.requireNonNull(store, "store");
        this.finder = Objects.requireNonNull(finder, "finder");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.reprobeInterval = Objects.requireNonNull(reprobeInterval, "reprobeInterval");
    }

    public void prewarm(SafeSearchArea area, int limit, Consumer<RtpSafeLocation> sink) {
        Objects.requireNonNull(area, "area");
        Objects.requireNonNull(sink, "sink");
        if (limit <= 0) {
            return;
        }
        scheduler.async(() -> loadAndReprobe(area, limit, sink));
    }

    private void loadAndReprobe(SafeSearchArea area, int limit, Consumer<RtpSafeLocation> sink) {
        List<RtpColumn> columns;
        try {
            columns = store.load(area.world(), limit);
        } catch (RuntimeException failure) {
            log.warn(
                    "rtp pool pre-warm load failed for world {}: {}",
                    area.world().name(),
                    String.valueOf(failure.getMessage()));
            return;
        }
        reprobeNext(area, new ArrayDeque<>(columns), sink);
    }

    private void reprobeNext(SafeSearchArea area, Deque<RtpColumn> pending, Consumer<RtpSafeLocation> sink) {
        RtpColumn column = pending.poll();
        if (column == null) {
            return;
        }
        var ignored = finder.probeColumn(area, column.x(), column.z())
                .thenAccept(found -> onReprobed(area, pending, sink, found));
    }

    private void onReprobed(
            SafeSearchArea area,
            Deque<RtpColumn> pending,
            Consumer<RtpSafeLocation> sink,
            Optional<RtpSafeLocation> found) {
        found.ifPresent(sink);
        if (!pending.isEmpty()) {
            scheduler.asyncAfter(reprobeInterval, () -> reprobeNext(area, pending, sink));
        }
    }
}
