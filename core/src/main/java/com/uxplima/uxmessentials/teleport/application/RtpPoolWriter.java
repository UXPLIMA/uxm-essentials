package com.uxplima.uxmessentials.teleport.application;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.port.RtpPoolStore;
import com.uxplima.uxmessentials.teleport.domain.RtpColumn;

public final class RtpPoolWriter implements RtpPoolSink {

    private final RtpPoolStore store;
    private final Scheduler scheduler;
    private final Logger log;
    private final ConcurrentHashMap<UUID, ConcurrentHashMap<Long, RtpColumn>> buffers = new ConcurrentHashMap<>();

    public RtpPoolWriter(RtpPoolStore store, Scheduler scheduler, Logger log) {
        this.store = Objects.requireNonNull(store, "store");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public void record(RtpColumn column) {
        Objects.requireNonNull(column, "column");
        buffers.computeIfAbsent(column.world().uid(), id -> new ConcurrentHashMap<>())
                .put(packed(column), column);
    }

    @Override
    public void flush(WorldRef world) {
        Objects.requireNonNull(world, "world");
        Map<Long, RtpColumn> drained = buffers.remove(world.uid());
        if (drained == null || drained.isEmpty()) {
            return;
        }
        List<RtpColumn> batch = List.copyOf(drained.values());
        scheduler.async(() -> save(world, batch));
    }

    private void save(WorldRef world, Collection<RtpColumn> batch) {
        try {
            store.save(world, batch);
        } catch (RuntimeException failure) {
            log.warn("rtp pool persist failed for world {}: {}", world.name(), String.valueOf(failure.getMessage()));
        }
    }

    private static long packed(RtpColumn column) {
        return (((long) column.x()) << 32) ^ (column.z() & 0xFFFF_FFFFL);
    }
}
