package com.uxplima.uxmessentials.invrollback.adapter.outbound;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmessentials.invrollback.application.PruneSnapshots;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class SnapshotPruneSweep {

    private static final Duration INITIAL_DELAY = Duration.ofMinutes(5);

    private static final Duration PERIOD = Duration.ofMinutes(60);

    private final PruneSnapshots pruneSnapshots;
    private final Scheduler scheduler;
    private final Clock clock;
    private final boolean enabled;

    public SnapshotPruneSweep(PruneSnapshots pruneSnapshots, Scheduler scheduler, Clock clock, boolean enabled) {
        this.pruneSnapshots = Objects.requireNonNull(pruneSnapshots, "pruneSnapshots");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.enabled = enabled;
    }

    public AutoCloseable start() {
        if (!enabled) {
            return () -> {};
        }
        return scheduler.repeatGlobal(this::tick, INITIAL_DELAY, PERIOD);
    }

    void tick() {
        scheduler.async(() -> pruneSnapshots.sweep(clock.instant()));
    }
}
