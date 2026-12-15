package com.uxplima.uxmessentials.presence.adapter.outbound;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.presence.application.MarkAfk;
import com.uxplima.uxmessentials.presence.application.port.PresenceStore;
import com.uxplima.uxmessentials.presence.domain.PlayerPresence;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class AfkSweep {

    private final Scheduler scheduler;
    private final PresenceStore store;
    private final MarkAfk markAfk;
    private final Logger log;
    private final Duration interval;
    private final Duration idleThreshold;
    private final BooleanSupplier running;
    private final Clock clock;

    public AfkSweep(
            Scheduler scheduler,
            PresenceStore store,
            MarkAfk markAfk,
            Logger log,
            Duration interval,
            Duration idleThreshold,
            BooleanSupplier running,
            Clock clock) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.store = Objects.requireNonNull(store, "store");
        this.markAfk = Objects.requireNonNull(markAfk, "markAfk");
        this.log = Objects.requireNonNull(log, "log");
        this.interval = Objects.requireNonNull(interval, "interval");
        this.idleThreshold = Objects.requireNonNull(idleThreshold, "idleThreshold");
        this.running = Objects.requireNonNull(running, "running");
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
            flipIdlePlayers();
        } catch (RuntimeException failure) {
            log.error("auto-afk sweep failed", failure);
        }
        scheduleNext();
    }

    private void flipIdlePlayers() {
        if (idleThreshold.isZero() || idleThreshold.isNegative()) {
            return;
        }
        var now = clock.instant();
        for (Map.Entry<PlayerRef, PlayerPresence> entry : store.snapshotAll().entrySet()) {
            if (entry.getValue().isIdlePast(now, idleThreshold)) {
                PlayerRef who = entry.getKey();
                scheduler.onEntity(who, () -> markAfk.markAuto(who));
            }
        }
    }
}
