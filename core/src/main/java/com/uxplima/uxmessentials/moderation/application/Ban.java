package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.SanctionBroadcast;
import com.uxplima.uxmessentials.moderation.application.port.SanctionSync;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.AddressStrictness;
import com.uxplima.uxmessentials.moderation.domain.BanEntry;
import com.uxplima.uxmessentials.moderation.domain.DrawnReason;
import com.uxplima.uxmessentials.moderation.domain.IpBan;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.ModerationError;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerTempbanned;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.IpHistoryStore;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public final class Ban {

    public static final Duration PERMANENT_SPAN = Duration.ofDays(365_000L);

    private static final String PERMANENT_LABEL = "permanent";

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
    private final AddressStrictness strictness;
    private final IpHistoryStore ipHistory;
    private final Clock clock;

    public Ban(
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
            AddressStrictness strictness,
            IpHistoryStore ipHistory,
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
        this.strictness = Objects.requireNonNull(strictness, "strictness");
        this.ipHistory = Objects.requireNonNull(ipHistory, "ipHistory");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public static Optional<Instant> endOf(TempbanState.Active ban) {
        return SanctionStrength.endOf(ban);
    }

    public static Optional<Instant> endOf(BanEntry ban) {
        Objects.requireNonNull(ban, "ban");
        return SanctionStrength.endOf(ban.issuedAt(), ban.until());
    }

    public Result<TempbanState.Active, ModerationError> ban(
            PlayerRef actor, PlayerRef target, Optional<String> reason, boolean silent) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(reason, "reason");
        if (guard.isExempt(target)) {
            return refuseExempt(actor, actor, target, reason);
        }
        Instant now = clock.instant();
        TempbanState.Active ban = proposal(actor, reason, Optional.empty(), now);
        Predicate<TempbanState.Active> longer =
                GuardedWrite.outlasting(SanctionStrength.endOf(ban), SanctionStrength::endOf);
        return switch (GuardedWrite.storeBan(repository, target, ban, now, longer)) {
            case GuardedWrite.Kept<TempbanState.Active> kept -> {
                audit.tempbanned(actor, target, label(ban), false, SanctionStrength.HELD);
                if (capped(ban)) {
                    notifier.send(actor, ModerationMessageKey.MOD_DURATION_CAPPED, capLabel(spanOf(ban)));
                }
                GuardedWrite.tellBanKept(notifier, actor, target, kept.running(), now);
                yield Result.err(ModerationError.LONGER_BAN_RUNNING);
            }
            case GuardedWrite.Stored<TempbanState.Active> stored -> {
                announce(actor, actor, target, ban, silent, now);
                yield Result.ok(ban);
            }
        };
    }

    Result<EscalationOutcome, ModerationError> escalate(
            PlayerRef actor,
            PlayerRef told,
            PlayerRef target,
            Optional<String> reason,
            Optional<DrawnReason> drawn,
            boolean silent) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(told, "told");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(reason, "reason");
        if (guard.isExempt(target)) {
            return refuseExempt(actor, told, target, reason);
        }
        Instant now = clock.instant();
        TempbanState.Active ban = proposal(actor, reason, drawn, now);
        Predicate<TempbanState.Active> atLeastAsLong =
                GuardedWrite.notOutlastedBy(SanctionStrength.endOf(ban), SanctionStrength::endOf);
        return switch (GuardedWrite.storeBan(repository, target, ban, now, atLeastAsLong)) {
            case GuardedWrite.Kept<TempbanState.Active> kept -> {
                audit.tempbanned(actor, target, label(ban), false, SanctionStrength.HELD);
                yield Result.ok(EscalationOutcome.ALREADY_STRONGER);
            }
            case GuardedWrite.Stored<TempbanState.Active> stored -> {
                announce(actor, told, target, ban, silent, now);
                yield Result.ok(stored.replacedRunning() ? EscalationOutcome.EXTENDED : EscalationOutcome.APPLIED);
            }
        };
    }

    private <T> Result<T, ModerationError> refuseExempt(
            PlayerRef actor, PlayerRef told, PlayerRef target, Optional<String> reason) {
        audit.tempbanned(actor, target, PERMANENT_LABEL, false, reason);
        notifier.send(told, ModerationError.TARGET_EXEMPT.messageKey());
        return Result.err(ModerationError.TARGET_EXEMPT);
    }

    private TempbanState.Active proposal(
            PlayerRef actor, Optional<String> reason, Optional<DrawnReason> drawn, Instant now) {
        Duration effective = limit.cap(actor, "ban", PERMANENT_SPAN);
        return (TempbanState.Active) TempbanState.active(now.plus(effective), Issuer.of(actor), reason, now, drawn);
    }

    private static Duration spanOf(TempbanState.Active ban) {
        return Duration.between(ban.issuedAt(), ban.until());
    }

    private static boolean capped(TempbanState.Active ban) {
        return SanctionStrength.endOf(ban).isPresent();
    }

    private static String label(TempbanState.Active ban) {
        return capped(ban) ? SanctionDuration.format(spanOf(ban)) : PERMANENT_LABEL;
    }

    private void announce(
            PlayerRef actor, PlayerRef told, PlayerRef target, TempbanState.Active ban, boolean silent, Instant now) {
        boolean capped = capped(ban);
        Duration effective = spanOf(ban);
        Instant expiry = ban.until();
        Optional<String> reason = ban.reason();
        Optional<DrawnReason> drawn = ban.drawnReason();
        history.ban(actor, target, reason, drawn, capped ? Optional.of(expiry) : Optional.empty(), now);
        BanScreen.of(ban, now).kick(sanctions, notifier, target);
        events.publish(new PlayerTempbanned(target, ban, now));
        audit.tempbanned(actor, target, label(ban), true, reason);
        notifier.send(told, ModerationMessageKey.BAN_APPLIED, Map.of("player", target.name()));
        if (capped) {
            notifier.send(told, ModerationMessageKey.MOD_DURATION_CAPPED, capLabel(effective));
        }
        sync.banChanged(target);
        fanOutToIps(actor, told, target, reason, drawn, capped ? Optional.of(expiry) : Optional.empty(), now);
        if (!silent) {
            broadcast.announce(
                    broadcastKey(capped), broadcastPlaceholders(actor, target, reason, capped, effective), drawn);
        }
    }

    private void fanOutToIps(
            PlayerRef actor,
            PlayerRef told,
            PlayerRef target,
            Optional<String> reason,
            Optional<DrawnReason> drawn,
            Optional<Instant> until,
            Instant now) {
        if (!strictness.fansOutToIps() || guard.isExempt(target)) {
            return;
        }
        Set<String> ips = ipHistory.addressesOf(target.uuid());
        if (ips.isEmpty()) {
            return;
        }
        Optional<String> durationLabel = until.map(end -> SanctionDuration.format(Duration.between(now, end)));
        Predicate<IpBan> atLeastAsLong = GuardedWrite.notOutlastedBy(until, IpBan::until);
        int banned = 0;
        for (String ip : ips) {
            IpBan ipBan = new IpBan(ip, until, reason, Optional.of(target.uuid()), Issuer.of(actor), now, drawn);
            switch (GuardedWrite.store(GuardedWrite.ipBan(repository, ipBan), now, atLeastAsLong)) {
                case GuardedWrite.Kept<IpBan> kept ->
                    audit.ipBanned(actor, ip, Optional.of(target.uuid()), durationLabel, false, SanctionStrength.HELD);
                case GuardedWrite.Stored<IpBan> stored -> {
                    audit.ipBanned(actor, ip, Optional.of(target.uuid()), durationLabel, true, reason);
                    history.banIp(actor, Optional.of(target.uuid()), ip, reason, drawn, until, now);
                    banned++;
                }
            }
        }
        if (banned > 0) {
            notifier.send(told, ModerationMessageKey.MOD_BAN_STRICT_IP, Map.of("count", Integer.toString(banned)));
        }
    }

    private static MessageKey broadcastKey(boolean capped) {
        return capped ? ModerationMessageKey.MOD_BROADCAST_TEMPBAN : ModerationMessageKey.MOD_BROADCAST_BAN;
    }

    private static Map<String, String> broadcastPlaceholders(
            PlayerRef actor, PlayerRef target, Optional<String> reason, boolean capped, Duration effective) {
        if (capped) {
            return Map.of(
                    "actor", actor.name(),
                    "target", target.name(),
                    "reason", reason.orElse(""),
                    "duration", SanctionDuration.format(effective));
        }
        return Map.of("actor", actor.name(), "target", target.name(), "reason", reason.orElse(""));
    }

    private static Map<String, String> capLabel(Duration effective) {
        return Map.of("cap", SanctionDuration.format(effective));
    }
}
