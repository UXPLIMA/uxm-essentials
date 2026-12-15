package com.uxplima.uxmessentials.teleport.adapter.outbound;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.BudgetedSafeSearch;
import com.uxplima.uxmessentials.teleport.application.RtpPoolPrewarm;
import com.uxplima.uxmessentials.teleport.application.RtpPoolSink;
import com.uxplima.uxmessentials.teleport.application.port.SafeLocationQueue;
import com.uxplima.uxmessentials.teleport.domain.RtpColumn;
import com.uxplima.uxmessentials.teleport.domain.RtpSafeLocation;
import com.uxplima.uxmessentials.teleport.domain.SafeSearchArea;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PrewarmedSafeLocationQueue implements SafeLocationQueue {

    private final Scheduler scheduler;
    private final BudgetedSafeSearch search;
    private final BukkitRtpAreaSource areaSource;
    private final Logger log;
    private final BooleanSupplier running;
    private final RtpPoolSink poolSink;
    private final ConcurrentHashMap<UUID, ConcurrentLinkedQueue<RtpSafeLocation>> ready = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<UUID, AtomicBoolean> refilling = new ConcurrentHashMap<>();

    public PrewarmedSafeLocationQueue(
            Scheduler scheduler,
            BudgetedSafeSearch search,
            BukkitRtpAreaSource areaSource,
            Logger log,
            BooleanSupplier running,
            RtpPoolSink poolSink) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.search = Objects.requireNonNull(search, "search");
        this.areaSource = Objects.requireNonNull(areaSource, "areaSource");
        this.log = Objects.requireNonNull(log, "log");
        this.running = Objects.requireNonNull(running, "running");
        this.poolSink = Objects.requireNonNull(poolSink, "poolSink");
    }

    public RtpWorldSettings updateRadii(double minRadius, double maxRadius) {
        RtpWorldSettings updated = areaSource.updateRadii(minRadius, maxRadius);
        clear();
        return updated;
    }

    private RtpWorldSettings settings() {
        return areaSource.current();
    }

    @Override
    public Optional<RtpSafeLocation> poll(WorldRef world) {
        Objects.requireNonNull(world, "world");
        ConcurrentLinkedQueue<RtpSafeLocation> queue = ready.get(world.uid());
        if (queue == null) {
            return Optional.empty();
        }
        return area(world).flatMap(a -> pollWithin(queue, a));
    }

    @Override
    public Optional<RtpSafeLocation> urgentSearch(WorldRef world) {
        Objects.requireNonNull(world, "world");
        Optional<RtpSafeLocation> queued = poll(world);
        if (queued.isEmpty()) {
            requestRefill(world);
        }
        return queued;
    }

    @Override
    public boolean hasQueue(WorldRef world) {
        Objects.requireNonNull(world, "world");
        return area(world).isPresent();
    }

    @Override
    public void requestRefill(WorldRef world) {
        Objects.requireNonNull(world, "world");
        if (!running.getAsBoolean()) {
            return;
        }
        ConcurrentLinkedQueue<RtpSafeLocation> queue =
                ready.computeIfAbsent(world.uid(), id -> new ConcurrentLinkedQueue<>());
        if (queue.size() >= settings().lowWaterMark()) {
            return;
        }
        AtomicBoolean guard = refilling.computeIfAbsent(world.uid(), id -> new AtomicBoolean());
        if (guard.compareAndSet(false, true)) {
            scheduler.async(() -> guarded(world, guard, () -> launchSearch(world, queue, guard, 0)));
        }
    }

    private void launchSearch(
            WorldRef world, ConcurrentLinkedQueue<RtpSafeLocation> queue, AtomicBoolean guard, int launched) {
        RtpWorldSettings current = settings();
        Optional<SafeSearchArea> area = area(world);
        if (!running.getAsBoolean()
                || queue.size() >= current.targetSize()
                || launched >= current.targetSize()
                || area.isEmpty()) {
            finishRefill(world, queue, guard, launched);
            return;
        }
        try {
            var ignored = search.search(area.get(), current.searchBudget())
                    .thenAccept(
                            found -> guarded(world, guard, () -> afterSearch(world, queue, guard, launched, found)));
        } catch (RuntimeException failure) {
            log.warn(
                    "rtp refill search failed to start for world {}: {}",
                    world.name(),
                    String.valueOf(failure.getMessage()));
            guard.set(false);
        }
    }

    private void afterSearch(
            WorldRef world,
            ConcurrentLinkedQueue<RtpSafeLocation> queue,
            AtomicBoolean guard,
            int launched,
            Optional<RtpSafeLocation> found) {
        found.ifPresent(location -> {
            queue.offer(location);
            poolSink.record(RtpColumn.of(location));
        });
        launchSearch(world, queue, guard, launched + 1);
    }

    private void guarded(WorldRef world, AtomicBoolean guard, Runnable step) {
        try {
            step.run();
        } catch (RuntimeException failure) {
            guard.set(false);
            log.warn("rtp refill failed for world {}: {}", world.name(), String.valueOf(failure.getMessage()));
        }
    }

    private void finishRefill(
            WorldRef world, ConcurrentLinkedQueue<RtpSafeLocation> queue, AtomicBoolean guard, int launched) {
        if (queue.isEmpty() && launched > 0) {
            log.debug("rtp refill produced no location for world {} after {} searches", world.name(), launched);
        }
        poolSink.flush(world);
        guard.set(false);
    }

    public void prewarm(RtpPoolPrewarm prewarm, WorldRef world, int limit) {
        Objects.requireNonNull(prewarm, "prewarm");
        Objects.requireNonNull(world, "world");
        if (!running.getAsBoolean()) {
            return;
        }
        area(world).ifPresent(a -> prewarm.prewarm(a, limit, location -> offerPrewarmed(world, location)));
    }

    private void offerPrewarmed(WorldRef world, RtpSafeLocation location) {
        if (!running.getAsBoolean()) {
            return;
        }
        ready.computeIfAbsent(world.uid(), id -> new ConcurrentLinkedQueue<>()).offer(location);
    }

    private static Optional<RtpSafeLocation> pollWithin(
            ConcurrentLinkedQueue<RtpSafeLocation> queue, SafeSearchArea area) {
        RtpSafeLocation candidate;
        while ((candidate = queue.poll()) != null) {
            if (candidate.stillWithin(area)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    private Optional<SafeSearchArea> area(WorldRef worldRef) {
        return areaSource.areaFor(worldRef);
    }

    public void clear() {
        ready.clear();
        refilling.clear();
    }
}
