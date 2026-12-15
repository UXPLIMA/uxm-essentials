package com.uxplima.uxmessentials.playerwarps.adapter.outbound;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.playerwarps.application.PurgeArchivedRentWarps;
import com.uxplima.uxmessentials.playerwarps.application.RentConfig;
import com.uxplima.uxmessentials.playerwarps.application.RentOutcome;
import com.uxplima.uxmessentials.playerwarps.application.RentReminders;
import com.uxplima.uxmessentials.playerwarps.application.SettleRent;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.RentReminderCandidate;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RentSweep extends AbstractPeriodicSweep {

    private final PlayerWarpRepository repository;
    private final SettleRent settle;
    private final RentReminders reminders;
    private final PurgeArchivedRentWarps purge;
    private final RentConfig config;

    public RentSweep(
            PlayerWarpRepository repository,
            SettleRent settle,
            RentReminders reminders,
            PurgeArchivedRentWarps purge,
            RentConfig config,
            Scheduler scheduler,
            Duration interval,
            Clock clock,
            Logger log) {
        super(scheduler, interval, clock, log);
        this.repository = Objects.requireNonNull(repository, "repository");
        this.settle = Objects.requireNonNull(settle, "settle");
        this.reminders = Objects.requireNonNull(reminders, "reminders");
        this.purge = Objects.requireNonNull(purge, "purge");
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    protected boolean enabled() {
        return config.enabled();
    }

    @Override
    public void sweepOnce() {
        Instant now = clock.instant();
        int charged = settleBatch(repository.dueForRent(now, BATCH_LIMIT));
        int retried = settleBatch(repository.suspendedForRent(BATCH_LIMIT));
        purge.purgeDue(BATCH_LIMIT);
        int reminded = remindBatch(now);
        if (charged + retried + reminded > 0) {
            log.info("event=playerwarp_rent_sweep charged={} retried={} reminded={}", charged, retried, reminded);
        }
    }

    private int settleBatch(List<PlayerWarp> warps) {
        int changed = 0;
        for (PlayerWarp warp : warps) {
            try {
                if (settle.settle(warp) != RentOutcome.UNCHANGED) {
                    changed++;
                }
            } catch (RuntimeException failure) {
                log.error("event=playerwarp_rent_settle_failed warp=" + warpId(warp), failure);
            }
        }
        return changed;
    }

    private int remindBatch(Instant now) {
        if (config.reminderWindows().isEmpty()) {
            return 0;
        }
        Instant horizon = now.plus(config.widestReminderWindow());
        int sent = 0;
        List<RentReminderCandidate> candidates =
                repository.remindableForRent(now, horizon, config.maxReminderStage(), BATCH_LIMIT);
        for (RentReminderCandidate candidate : candidates) {
            try {
                if (reminders.remind(candidate)) {
                    sent++;
                }
            } catch (RuntimeException failure) {
                log.error(
                        "event=playerwarp_rent_reminder_failed warp="
                                + candidate.id().value(),
                        failure);
            }
        }
        return sent;
    }
}
