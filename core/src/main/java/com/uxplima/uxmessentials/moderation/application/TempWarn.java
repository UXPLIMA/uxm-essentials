package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.SanctionBroadcast;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.ModerationError;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.moderation.domain.Warn;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerWarned;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;

public final class TempWarn {

    private final ModerationRepository repository;
    private final ModerationGuard guard;
    private final Notifier notifier;
    private final ModerationAudit audit;
    private final DomainEventPublisher events;
    private final SanctionHistoryRecorder history;
    private final SanctionBroadcast broadcast;
    private final WarnEscalator escalator;
    private final Clock clock;

    public TempWarn(
            ModerationRepository repository,
            ModerationGuard guard,
            Notifier notifier,
            ModerationAudit audit,
            DomainEventPublisher events,
            SanctionHistoryRecorder history,
            SanctionBroadcast broadcast,
            WarnEscalator escalator,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.guard = Objects.requireNonNull(guard, "guard");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.events = Objects.requireNonNull(events, "events");
        this.history = Objects.requireNonNull(history, "history");
        this.broadcast = Objects.requireNonNull(broadcast, "broadcast");
        this.escalator = Objects.requireNonNull(escalator, "escalator");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Result<PlayerWarned, ModerationError> warn(
            PlayerRef actor, PlayerRef target, String rawDuration, Optional<String> reason, boolean silent) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(rawDuration, "rawDuration");
        Objects.requireNonNull(reason, "reason");
        if (guard.isExempt(target)) {
            audit.warned(actor, target, false, reason);
            notifier.send(actor, ModerationError.TARGET_EXEMPT.messageKey());
            return Result.err(ModerationError.TARGET_EXEMPT);
        }
        Optional<Duration> span = SanctionDuration.parse(rawDuration).duration();
        if (span.isEmpty()) {
            audit.warned(actor, target, false, reason);
            notifier.send(actor, ModerationError.BAD_DURATION.messageKey());
            return Result.err(ModerationError.BAD_DURATION);
        }
        return apply(actor, target, span.get(), reason, silent);
    }

    private Result<PlayerWarned, ModerationError> apply(
            PlayerRef actor, PlayerRef target, Duration span, Optional<String> reason, boolean silent) {
        Instant now = clock.instant();
        Instant lapse = now.plus(span);
        Warn warn = Warn.timed(Issuer.of(actor), reason, now, lapse);
        repository.ensureUserExists(target, now);
        int total = repository.appendWarn(target, warn);
        PlayerWarned event = new PlayerWarned(target, warn, total);
        history.warn(actor, target, reason, Optional.of(lapse));
        notifier.send(
                target,
                ModerationMessageKey.WARN_NOTIFY_TARGET,
                Map.of("reason", SanctionReasons.shown(notifier::render, target, reason, Optional.empty())));
        events.publish(event);
        audit.warned(actor, target, true, reason);
        notifier.send(actor, ModerationMessageKey.TEMPWARN_APPLIED, applied(target, total, span));
        if (!silent) {
            broadcast.announce(
                    ModerationMessageKey.MOD_BROADCAST_WARN,
                    Map.of("actor", actor.name(), "target", target.name(), "reason", reason.orElse("")));
        }
        escalator.escalate(actor, target, total, reason, silent);
        return Result.ok(event);
    }

    private static Map<String, String> applied(PlayerRef target, int total, Duration span) {
        return Map.of(
                "player", target.name(),
                "count", Integer.toString(total),
                "duration", SanctionDuration.format(span));
    }
}
