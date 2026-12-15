package com.uxplima.uxmessentials.messaging.adapter.outbound;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;
import java.util.function.BooleanSupplier;

import com.uxplima.uxmessentials.messaging.application.port.MailRepository;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class MailExpirySweep {

    private final Scheduler scheduler;
    private final MailRepository mail;
    private final Duration interval;
    private final Duration retention;
    private final BooleanSupplier running;
    private final Logger log;
    private final Clock clock;

    public MailExpirySweep(
            Scheduler scheduler,
            MailRepository mail,
            Duration interval,
            Duration retention,
            BooleanSupplier running,
            Logger log,
            Clock clock) {
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.mail = Objects.requireNonNull(mail, "mail");
        this.interval = Objects.requireNonNull(interval, "interval");
        this.retention = Objects.requireNonNull(retention, "retention");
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
            purgeExpired();
        } catch (RuntimeException failure) {
            log.error("mail expiry sweep failed", failure);
        }
        scheduleNext();
    }

    private void purgeExpired() {
        if (retention.isZero() || retention.isNegative()) {
            return;
        }
        int removed = mail.deleteSentBefore(clock.instant().minus(retention));
        if (removed > 0) {
            log.debug("mail expiry sweep removed {} expired item(s)", removed);
        }
    }
}
