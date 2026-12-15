package com.uxplima.uxmessentials.playerwarps.adapter.outbound;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
abstract class AbstractPeriodicSweep {

    protected static final int BATCH_LIMIT = 500;

    private final Scheduler scheduler;
    private final Duration interval;
    protected final Clock clock;
    protected final Logger log;
    private volatile boolean running;

    protected AbstractPeriodicSweep(Scheduler scheduler, Duration interval, Clock clock, Logger log) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.interval = Objects.requireNonNull(interval, "interval");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.log = Objects.requireNonNull(log, "log");
    }

    public void start() {
        if (!enabled()) {
            return;
        }
        running = true;
        if (passOnStart()) {
            pass();
        } else {
            scheduleNext();
        }
    }

    public void stop() {
        running = false;
    }

    private void scheduleNext() {
        if (running) {
            scheduler.asyncAfter(untilNextPass(), this::tick);
        }
    }

    private void tick() {
        if (running) {
            pass();
        }
    }

    private void pass() {
        scheduler.async(() -> {
            try {
                sweepOnce();
            } catch (RuntimeException failure) {
                log.error("event=playerwarp_sweep_failed sweep=" + getClass().getSimpleName(), failure);
            } finally {
                scheduleNext();
            }
        });
    }

    protected Duration untilNextPass() {
        return interval;
    }

    protected boolean passOnStart() {
        return false;
    }

    protected abstract boolean enabled();

    public abstract void sweepOnce();

    protected static String warpId(PlayerWarp warp) {
        return warp.id().map(id -> Long.toString(id.value())).orElse("?");
    }
}
