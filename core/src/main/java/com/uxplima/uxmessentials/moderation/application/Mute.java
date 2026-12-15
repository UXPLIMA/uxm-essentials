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
import com.uxplima.uxmessentials.moderation.domain.DrawnReason;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.ModerationError;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerMuted;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;

public final class Mute {

    private final ModerationRepository repository;
    private final ModerationGuard guard;
    private final Notifier notifier;
    private final ModerationAudit audit;
    private final DomainEventPublisher events;
    private final SanctionHistoryRecorder history;
    private final SanctionDurationLimit limit;
    private final SanctionBroadcast broadcast;
    private final SanctionSync sync;
    private final Clock clock;

    public Mute(
            ModerationRepository repository,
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

    public Result<MuteState, ModerationError> mute(
            PlayerRef actor, PlayerRef target, String rawDuration, Optional<String> reason, boolean silent) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(reason, "reason");
        if (guard.isExempt(target)) {
            return reject(actor, actor, target, rawDuration, reason, ModerationError.TARGET_EXEMPT);
        }
        SanctionDuration.Parsed parsed = SanctionDuration.parse(rawDuration);
        if (parsed.malformed()) {
            return reject(actor, actor, target, rawDuration, reason, ModerationError.BAD_DURATION);
        }
        Instant now = clock.instant();
        Plan plan = plan(actor, parsed);
        MuteState mute = proposal(actor, plan, reason, Optional.empty(), now);
        Predicate<MuteState> longer = GuardedWrite.outlasting(mute.expiry(), MuteState::expiry);
        return switch (GuardedWrite.storeMute(repository, target, mute, now, longer)) {
            case GuardedWrite.Kept<MuteState> kept -> {
                audit.muted(actor, target, label(rawDuration), false, reason);
                GuardedWrite.tellKept(
                        notifier,
                        actor,
                        kept.running().expiry(),
                        now,
                        ModerationMessageKey.MUTE_ALREADY_PERMANENT,
                        ModerationMessageKey.MUTE_ALREADY_TIMED,
                        Map.of("player", target.name()));
                yield Result.err(ModerationError.ALREADY_MUTED);
            }
            case GuardedWrite.Stored<MuteState> stored -> {
                announce(actor, actor, target, mute, plan, reason, Optional.empty(), silent, now);
                yield Result.ok(mute);
            }
        };
    }

    public Result<MuteState, ModerationError> tempmute(
            PlayerRef actor, PlayerRef target, String rawDuration, Optional<String> reason, boolean silent) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(rawDuration, "rawDuration");
        Objects.requireNonNull(reason, "reason");
        if (!guard.isExempt(target)
                && SanctionDuration.parse(rawDuration).duration().isEmpty()) {
            return reject(actor, actor, target, rawDuration, reason, ModerationError.BAD_DURATION);
        }
        return mute(actor, target, rawDuration, reason, silent);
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
        Objects.requireNonNull(reason, "reason");
        if (guard.isExempt(target)) {
            return reject(actor, told, target, rawDuration, reason, ModerationError.TARGET_EXEMPT);
        }
        SanctionDuration.Parsed parsed = SanctionDuration.parse(rawDuration);
        if (parsed.malformed()) {
            return reject(actor, told, target, rawDuration, reason, ModerationError.BAD_DURATION);
        }
        Instant now = clock.instant();
        Plan plan = plan(actor, parsed);
        MuteState mute = proposal(actor, plan, reason, drawn, now);
        Predicate<MuteState> atLeastAsLong = GuardedWrite.notOutlastedBy(mute.expiry(), MuteState::expiry);
        return switch (GuardedWrite.storeMute(repository, target, mute, now, atLeastAsLong)) {
            case GuardedWrite.Kept<MuteState> kept -> {
                audit.muted(
                        actor, target, plan.effective().map(SanctionDuration::format), false, SanctionStrength.HELD);
                yield Result.ok(EscalationOutcome.ALREADY_STRONGER);
            }
            case GuardedWrite.Stored<MuteState> stored -> {
                announce(actor, told, target, mute, plan, reason, drawn, silent, now);
                yield Result.ok(stored.replacedRunning() ? EscalationOutcome.EXTENDED : EscalationOutcome.APPLIED);
            }
        };
    }

    private Plan plan(PlayerRef actor, SanctionDuration.Parsed parsed) {
        Duration requested = parsed.duration().orElse(Ban.PERMANENT_SPAN);
        Duration span = limit.cap(actor, "mute", requested);
        boolean capped = span.compareTo(requested) < 0;
        return new Plan(span, capped, parsed.duration().isPresent() || capped);
    }

    private record Plan(Duration span, boolean capped, boolean timed) {

        Optional<Duration> effective() {
            return timed ? Optional.of(span) : Optional.empty();
        }
    }

    private static MuteState proposal(
            PlayerRef actor, Plan plan, Optional<String> reason, Optional<DrawnReason> drawn, Instant now) {
        Issuer issuer = Issuer.of(actor);
        return plan.timed()
                ? MuteState.timed(now.plus(plan.span()), issuer, reason, now, drawn)
                : MuteState.permanent(issuer, reason, now, drawn);
    }

    private void announce(
            PlayerRef actor,
            PlayerRef told,
            PlayerRef target,
            MuteState mute,
            Plan plan,
            Optional<String> reason,
            Optional<DrawnReason> drawn,
            boolean silent,
            Instant now) {
        Duration span = plan.span();
        Optional<Duration> effective = plan.effective();
        history.mute(actor, target, reason, drawn, effective.map(now::plus));
        notifyTarget(target, effective, reason);
        sync.muteChanged(target);
        events.publish(new PlayerMuted(target, mute, now));
        audit.muted(actor, target, effective.map(SanctionDuration::format), true, reason);
        if (plan.capped()) {
            notifier.send(told, ModerationMessageKey.MOD_DURATION_CAPPED, Map.of("cap", SanctionDuration.format(span)));
        }
        confirmToActor(told, target, effective);
        if (!silent) {
            broadcastMute(actor, target, reason, drawn, effective);
        }
    }

    private void confirmToActor(PlayerRef actor, PlayerRef target, Optional<Duration> effective) {
        effective.ifPresentOrElse(
                span -> notifier.send(
                        actor,
                        ModerationMessageKey.MUTE_APPLIED_TIMED,
                        Map.of("player", target.name(), "duration", SanctionDuration.format(span))),
                () -> notifier.send(actor, ModerationMessageKey.MUTE_APPLIED, Map.of("player", target.name())));
    }

    private void broadcastMute(
            PlayerRef actor,
            PlayerRef target,
            Optional<String> reason,
            Optional<DrawnReason> drawn,
            Optional<Duration> effective) {
        broadcast.announce(
                ModerationMessageKey.MOD_BROADCAST_MUTE,
                Map.of(
                        "actor", actor.name(),
                        "target", target.name(),
                        "reason", reason.orElse(""),
                        "duration", effective.map(SanctionDuration::format).orElse(SanctionBroadcast.PERMANENT)),
                drawn);
    }

    private String permanent(PlayerRef viewer) {
        return notifier.fragment(viewer, ModerationMessageKey.MOD_GUI_VALUE_PERMANENT, Map.of());
    }

    private void notifyTarget(PlayerRef target, Optional<Duration> effective, Optional<String> reason) {
        Map<String, String> ph = Map.of(
                "duration", effective.map(SanctionDuration::format).orElseGet(() -> permanent(target)),
                "reason", SanctionReasons.shown(notifier::render, target, reason, Optional.empty()));
        notifier.send(target, ModerationMessageKey.MUTE_NOTIFY_TARGET, ph);
    }

    private <T> Result<T, ModerationError> reject(
            PlayerRef actor,
            PlayerRef told,
            PlayerRef target,
            String rawDuration,
            Optional<String> reason,
            ModerationError error) {
        audit.muted(actor, target, label(rawDuration), false, reason);
        notifier.send(told, error.messageKey());
        return Result.err(error);
    }

    private static Optional<String> label(String rawDuration) {
        return rawDuration.isBlank() ? Optional.empty() : Optional.of(rawDuration);
    }
}
