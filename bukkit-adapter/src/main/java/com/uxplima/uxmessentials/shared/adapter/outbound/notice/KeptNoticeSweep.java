package com.uxplima.uxmessentials.shared.adapter.outbound.notice;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PendingPlayerNotices;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;

public final class KeptNoticeSweep {

    private static final Duration INITIAL_DELAY = Duration.ofMinutes(5);
    private static final Duration PERIOD = Duration.ofHours(1);

    private final PendingPlayerNotices pending;
    private final Duration keepFor;
    private final Scheduler scheduler;
    private final Clock clock;
    private final Logger log;

    public KeptNoticeSweep(
            PendingPlayerNotices pending, Duration keepFor, Scheduler scheduler, Clock clock, Logger log) {
        this.pending = Objects.requireNonNull(pending, "pending");
        this.keepFor = Objects.requireNonNull(keepFor, "keepFor");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.log = Objects.requireNonNull(log, "log");
    }

    public AutoCloseable start() {
        return scheduler.repeatGlobal(() -> scheduler.async(this::sweep), INITIAL_DELAY, PERIOD);
    }

    void sweep() {
        try {
            int dropped = pending.purgeOlderThan(clock.instant().minus(keepFor));
            if (dropped > 0) {
                log.info("event=player_notices_expired dropped={}", dropped);
            }
        } catch (RuntimeException failure) {
            log.error("failed to drop the expired kept player lines", failure);
        }
    }
}
