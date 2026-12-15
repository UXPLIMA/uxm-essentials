package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.SanctionBroadcast;
import com.uxplima.uxmessentials.moderation.application.port.SanctionSync;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.DrawnReason;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.ModerationError;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerTempbanned;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;

public final class TempBan {

    private final ModerationRepository repository;
    private final Sanctions sanctions;
    private final ModerationGuard guard;
    private final Notifier notifier;
    private final ModerationAudit audit;
    private final DomainEventPublisher events;
    private final SanctionHistoryRecorder history;
    private final SanctionDurationLimit limit;
    private final SanctionBroadcast broadcast;
    private final SanctionSync sync;
    private final Clock clock;

    public TempBan(
            ModerationRepository repository,
            Sanctions sanctions,
            ModerationGuard guard,
            Notifier notifier,
            ModerationAudit audit,
            DomainEventPublisher events,
            SanctionHistoryRecorder history,
            SanctionDurationLimit limit,
            SanctionBroadcast broadcast,
            SanctionSync sync,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.sanctions = Objects.requireNonNull(sanctions, "sanctions");
        this.guard = Objects.requireNonNull(guard, "guard");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.events = Objects.requireNonNull(events, "events");
        this.history = Objects.requireNonNull(history, "history");
        this.limit = Objects.requireNonNull(limit, "limit");
        this.broadcast = Objects.requireNonNull(broadcast, "broadcast");
        this.sync = Objects.requireNonNull(sync, "sync");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Result<TempbanState.Active, ModerationError> tempban(
            PlayerRef actor, PlayerRef target, String rawDuration, Optional<String> reason, boolean silent) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(rawDuration, "rawDuration");
        Objects.requireNonNull(reason, "reason");
        if (guard.isExempt(target)) {
            return reject(actor, actor, target, rawDuration, reason, ModerationError.TARGET_EXEMPT);
        }
        Optional<Duration> requested = SanctionDuration.parse(rawDuration).duration();
        if (requested.isEmpty()) {
            return reject(actor, actor, target, rawDuration, reason, ModerationError.BAD_DURATION);
        }
        if (tooLong(requested.get())) {
            return rejectTooLong(actor, actor, target, rawDuration, reason);
        }
        Instant now = clock.instant();
        Duration span = limit.cap(actor, "ban", requested.get());
        TempbanState.Active ban = proposal(actor, span, reason, Optional.empty(), now);
        Predicate<TempbanState.Active> longer =
                GuardedWrite.outlasting(SanctionStrength.endOf(ban), SanctionStrength::endOf);
        return switch (GuardedWrite.storeBan(repository, target, ban, now, longer)) {
            case GuardedWrite.Kept<TempbanState.Active> kept -> {
                audit.tempbanned(actor, target, SanctionDuration.format(span), false, SanctionStrength.HELD);
                if (span.compareTo(requested.get()) < 0) {
                    tellCapped(actor, span);
                }
                GuardedWrite.tellBanKept(notifier, actor, target, kept.running(), now);
                yield Result.err(ModerationError.LONGER_BAN_RUNNING);
            }
            case GuardedWrite.Stored<TempbanState.Active> stored -> {
                announce(actor, actor, target, ban, span, span.compareTo(requested.get()) < 0, silent, now);
                yield Result.ok(ban);
            }
        };
    }

    Result<EscalationOutcome, ModerationError> escalate(
            PlayerRef actor,
            PlayerRef told,
            PlayerRef target,
            String rawDuration,
            Optional<String> reason,
            Optional<DrawnReason> drawn,
            boolean silent) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(told, "told");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(rawDuration, "rawDuration");
        Objects.requireNonNull(reason, "reason");
        if (guard.isExempt(target)) {
            return reject(actor, told, target, rawDuration, reason, ModerationError.TARGET_EXEMPT);
        }
        Optional<Duration> requested = SanctionDuration.parse(rawDuration).duration();
        if (requested.isEmpty()) {
            return reject(actor, told, target, rawDuration, reason, ModerationError.BAD_DURATION);
        }
        if (tooLong(requested.get())) {
            return rejectTooLong(actor, told, target, rawDuration, reason);
        }
        Instant now = clock.instant();
        Duration span = limit.cap(actor, "ban", requested.get());
        TempbanState.Active ban = proposal(actor, span, reason, drawn, now);
        Predicate<TempbanState.Active> atLeastAsLong =
                GuardedWrite.notOutlastedBy(SanctionStrength.endOf(ban), SanctionStrength::endOf);
        return switch (GuardedWrite.storeBan(repository, target, ban, now, atLeastAsLong)) {
            case GuardedWrite.Kept<TempbanState.Active> kept -> {
                audit.tempbanned(actor, target, SanctionDuration.format(span), false, SanctionStrength.HELD);
                yield Result.ok(EscalationOutcome.ALREADY_STRONGER);
            }
            case GuardedWrite.Stored<TempbanState.Active> stored -> {
                announce(actor, told, target, ban, span, span.compareTo(requested.get()) < 0, silent, now);
                yield Result.ok(stored.replacedRunning() ? EscalationOutcome.EXTENDED : EscalationOutcome.APPLIED);
            }
        };
    }

    private static TempbanState.Active proposal(
            PlayerRef actor, Duration span, Optional<String> reason, Optional<DrawnReason> drawn, Instant now) {
        return (TempbanState.Active) TempbanState.active(now.plus(span), Issuer.of(actor), reason, now, drawn);
    }

    private void announce(
            PlayerRef actor,
            PlayerRef told,
            PlayerRef target,
            TempbanState.Active ban,
            Duration span,
            boolean capped,
            boolean silent,
            Instant now) {
        Optional<String> reason = ban.reason();
        history.ban(actor, target, reason, ban.drawnReason(), Optional.of(ban.until()), now);
        BanScreen.of(ban, now).kick(sanctions, notifier, target);
        sync.banChanged(target);
        events.publish(new PlayerTempbanned(target, ban, now));
        audit.tempbanned(actor, target, SanctionDuration.format(span), true, reason);
        if (capped) {
            tellCapped(told, span);
        }
        notifier.send(
                told,
                ModerationMessageKey.TEMPBAN_APPLIED,
                Map.of("player", target.name(), "duration", SanctionDuration.format(span)));
        if (!silent) {
            broadcast.announce(
                    ModerationMessageKey.MOD_BROADCAST_TEMPBAN,
                    Map.of(
                            "actor", actor.name(),
                            "target", target.name(),
                            "reason", reason.orElse(""),
                            "duration", SanctionDuration.format(span)),
                    ban.drawnReason());
        }
    }

    private void tellCapped(PlayerRef actor, Duration span) {
        notifier.send(actor, ModerationMessageKey.MOD_DURATION_CAPPED, Map.of("cap", SanctionDuration.format(span)));
    }

    private static boolean tooLong(Duration span) {
        return span.compareTo(Ban.PERMANENT_SPAN) >= 0;
    }

    private <T> Result<T, ModerationError> rejectTooLong(
            PlayerRef actor, PlayerRef told, PlayerRef target, String rawDuration, Optional<String> reason) {
        audit.tempbanned(actor, target, rawDuration, false, reason);
        notifier.send(told, ModerationMessageKey.TEMPBAN_TOO_LONG);
        return Result.err(ModerationError.BAD_DURATION);
    }

    private <T> Result<T, ModerationError> reject(
            PlayerRef actor,
            PlayerRef told,
            PlayerRef target,
            String rawDuration,
            Optional<String> reason,
            ModerationError error) {
        Optional<String> label = rawDuration.isBlank() ? Optional.empty() : Optional.of(rawDuration);
        audit.tempbanned(actor, target, label.orElse(""), false, reason);
        notifier.send(told, error.messageKey());
        return Result.err(error);
    }
}
