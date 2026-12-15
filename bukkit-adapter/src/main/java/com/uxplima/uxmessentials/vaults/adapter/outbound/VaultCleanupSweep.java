package com.uxplima.uxmessentials.vaults.adapter.outbound;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.vaults.application.PurgeInactiveVaults;
import com.uxplima.uxmessentials.vaults.application.port.VaultAudit;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VaultCleanupSweep {

    private final Scheduler scheduler;
    private final PurgeInactiveVaults purge;
    private final VaultAudit audit;
    private final Duration interval;
    private final Duration inactiveFor;
    private final BooleanSupplier running;
    private final Logger log;
    private final Clock clock;

    public VaultCleanupSweep(
            Scheduler scheduler,
            PurgeInactiveVaults purge,
            VaultAudit audit,
            Duration interval,
            Duration inactiveFor,
            BooleanSupplier running,
            Logger log,
            Clock clock) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.purge = Objects.requireNonNull(purge, "purge");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.interval = Objects.requireNonNull(interval, "interval");
        this.inactiveFor = Objects.requireNonNull(inactiveFor, "inactiveFor");
        this.running = Objects.requireNonNull(running, "running");
        this.log = Objects.requireNonNull(log, "log");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void start() {
        scheduleNext();
    }

    private void scheduleNext() {
        if (!running.getAsBoolean()) {
            return;
        }
        scheduler.asyncAfter(interval, this::sweepOnce);
    }

    private void sweepOnce() {
        if (!running.getAsBoolean()) {
            return;
        }
        try {
            purgeInactive();
        } catch (RuntimeException failure) {
            log.error("vault cleanup sweep failed", failure);
        }
        scheduleNext();
    }

    private void purgeInactive() {
        int removed = purge.purge(inactiveFor, clock.instant());
        if (removed > 0) {
            log.info("vault cleanup sweep purged {} inactive vault(s)", removed);
            audit.purged(removed);
        }
    }
}
