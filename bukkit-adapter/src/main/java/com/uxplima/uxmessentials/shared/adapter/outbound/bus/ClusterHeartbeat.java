package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.time.Duration;
import java.util.Objects;
import java.util.function.LongSupplier;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.network.ServerPing;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ClusterHeartbeat {

    private final BusPublisher publisher;
    private final Scheduler scheduler;
    private final Logger log;
    private final Duration interval;
    private final LongSupplier clock;
    private final long bootNonce;
    private volatile boolean running;

    public ClusterHeartbeat(
            BusPublisher publisher, Scheduler scheduler, Duration interval, long bootNonce, Logger log) {
        this(publisher, scheduler, interval, bootNonce, log, System::currentTimeMillis);
    }

    ClusterHeartbeat(
            BusPublisher publisher,
            Scheduler scheduler,
            Duration interval,
            long bootNonce,
            Logger log,
            LongSupplier clock) {
        this.publisher = Objects.requireNonNull(publisher, "publisher");
        this.bootNonce = bootNonce;
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
        this.interval = Objects.requireNonNull(interval, "interval");
        this.clock = Objects.requireNonNull(clock, "clock");
        if (interval.isNegative() || interval.isZero()) {
            throw new IllegalArgumentException("heartbeat interval must be positive: " + interval);
        }
    }

    public void start() {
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
        scheduler.asyncAfter(interval, this::tick);
    }

    private void tick() {
        if (!running) {
            return;
        }
        try {
            publisher.publish(new ServerPing(publisher.serverId(), clock.getAsLong(), bootNonce));
        } catch (RuntimeException failure) {
            log.error("cluster heartbeat publish failed", failure);
        }
        scheduleNext();
    }
}
