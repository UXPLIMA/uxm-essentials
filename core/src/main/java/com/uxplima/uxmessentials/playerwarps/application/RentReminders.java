package com.uxplima.uxmessentials.playerwarps.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.RentMailer;
import com.uxplima.uxmessentials.playerwarps.application.port.RentReminderCandidate;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerwarpsMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RentReminders {

    private final PlayerWarpRepository repository;
    private final RentMailer mailer;
    private final RentConfig config;
    private final Clock clock;

    public RentReminders(PlayerWarpRepository repository, RentMailer mailer, RentConfig config, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.mailer = Objects.requireNonNull(mailer, "mailer");
        this.config = Objects.requireNonNull(config, "config");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public boolean remind(RentReminderCandidate candidate) {
        Objects.requireNonNull(candidate, "candidate");
        if (!config.enabled() || config.reminderWindows().isEmpty()) {
            return false;
        }
        Instant now = clock.instant();
        int stage = stageFor(candidate.paidUntil(), now);
        if (stage <= candidate.remindedStage()) {
            return false;
        }
        mailer.mail(candidate.owner(), PlayerwarpsMessageKey.PWARP_RENT_REMINDER, placeholders(candidate, stage));
        repository.markRentReminded(candidate.id(), stage);
        return true;
    }

    int stageFor(Instant paidUntil, Instant now) {
        Duration remaining = Duration.between(now, paidUntil);
        if (remaining.isZero() || remaining.isNegative()) {
            return config.maxReminderStage();
        }
        int stage = 0;
        for (Duration window : config.reminderWindows()) {
            if (remaining.compareTo(window) <= 0) {
                stage++;
            }
        }
        return stage;
    }

    private Map<String, String> placeholders(RentReminderCandidate candidate, int stage) {
        long windowHours = config.reminderWindows().get(stage - 1).toHours();
        return Map.of(
                "warp", candidate.warp().value(),
                "hours", Long.toString(windowHours),
                "amount", config.amount().toPlainString(),
                "currency", config.currencyId());
    }
}
