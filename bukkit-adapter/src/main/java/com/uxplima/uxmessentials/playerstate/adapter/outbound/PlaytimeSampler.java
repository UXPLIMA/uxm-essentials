package com.uxplima.uxmessentials.playerstate.adapter.outbound;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.playerstate.application.port.AfkStatus;
import com.uxplima.uxmessentials.playerstate.application.port.PlaytimeRepository;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlaytimeSampler {

    private final Scheduler scheduler;
    private final PlaytimeRepository repository;
    private final AfkStatus afkStatus;
    private final Supplier<List<PlayerRef>> roster;
    private final Clock clock;
    private final ZoneId zone;

    private final boolean enabled;
    private final Duration interval;
    private final long intervalSeconds;

    private volatile boolean running;

    public PlaytimeSampler(
            Scheduler scheduler,
            PlaytimeRepository repository,
            AfkStatus afkStatus,
            Supplier<List<PlayerRef>> roster,
            Clock clock,
            boolean enabled,
            Duration interval) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.afkStatus = Objects.requireNonNull(afkStatus, "afkStatus");
        this.roster = Objects.requireNonNull(roster, "roster");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.zone = clock.getZone();
        this.enabled = enabled;
        this.interval = Objects.requireNonNull(interval, "interval");
        if (interval.isZero() || interval.isNegative()) {
            throw new IllegalArgumentException("interval must be positive: " + interval);
        }
        this.intervalSeconds = interval.toSeconds();
    }

    public void start() {
        if (!enabled) {
            return;
        }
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
        scheduler.onGlobal(() -> {
            if (!running) {
                return;
            }
            List<PlayerRef> online = roster.get();
            LocalDate day = LocalDate.now(clock.withZone(zone));
            for (PlayerRef ref : online) {
                scheduler.async(() -> sampleOne(ref, day));
            }
            scheduleNext();
        });
    }

    private void sampleOne(PlayerRef ref, LocalDate day) {
        if (afkStatus.isAfk(ref)) {
            repository.addSeconds(ref.uuid(), day, 0L, intervalSeconds);
        } else {
            repository.addSeconds(ref.uuid(), day, intervalSeconds, 0L);
        }
    }
}
