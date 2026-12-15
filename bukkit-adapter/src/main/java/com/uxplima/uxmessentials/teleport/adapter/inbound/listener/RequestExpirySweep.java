package com.uxplima.uxmessentials.teleport.adapter.inbound.listener;

import java.time.Duration;
import java.util.Objects;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.teleport.adapter.outbound.InMemoryRequestRegistry;
import com.uxplima.uxmessentials.teleport.application.AcceptTeleport;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RequestExpirySweep {

    private static final Duration INTERVAL = Duration.ofSeconds(1);

    private final Scheduler scheduler;
    private final InMemoryRequestRegistry requests;
    private final AcceptTeleport acceptTeleport;
    private final Logger log;
    private final BooleanSupplier running;

    public RequestExpirySweep(
            Scheduler scheduler,
            InMemoryRequestRegistry requests,
            AcceptTeleport acceptTeleport,
            Logger log,
            BooleanSupplier running) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.requests = Objects.requireNonNull(requests, "requests");
        this.acceptTeleport = Objects.requireNonNull(acceptTeleport, "acceptTeleport");
        this.log = Objects.requireNonNull(log, "log");
        this.running = Objects.requireNonNull(running, "running");
    }

    public void start() {
        scheduleNext();
    }

    private void scheduleNext() {
        if (!running.getAsBoolean()) {
            return;
        }
        scheduler.asyncAfter(INTERVAL, this::sweepOnce);
    }

    private void sweepOnce() {
        if (!running.getAsBoolean()) {
            return;
        }
        try {
            requests.snapshot().forEach(acceptTeleport::expireIfDue);
        } catch (RuntimeException failure) {
            log.error("tpa request-expiry sweep failed", failure);
        }
        scheduleNext();
    }
}
