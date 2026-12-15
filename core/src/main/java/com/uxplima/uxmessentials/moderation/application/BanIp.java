package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.SanctionSync;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.IpBan;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.ModerationError;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.SanctionDuration;
import com.uxplima.uxmessentials.moderation.domain.event.AltDetected;
import com.uxplima.uxmessentials.moderation.domain.event.PlayerIpBanned;
import com.uxplima.uxmessentials.shared.application.IpAlts;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;

public final class BanIp {

    private final ModerationRepository repository;
    private final Sanctions sanctions;
    private final ModerationGuard guard;
    private final SanctionSync sync;
    private final IpAlts ipAlts;
    private final Notifier notifier;
    private final ModerationAudit audit;
    private final DomainEventPublisher events;
    private final SanctionHistoryRecorder history;
    private final Clock clock;

    public BanIp(
            ModerationRepository repository,
            Sanctions sanctions,
            ModerationGuard guard,
            SanctionSync sync,
            IpAlts ipAlts,
            Notifier notifier,
            ModerationAudit audit,
            DomainEventPublisher events,
            SanctionHistoryRecorder history,
            Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.sanctions = Objects.requireNonNull(sanctions, "sanctions");
        this.guard = Objects.requireNonNull(guard, "guard");
        this.sync = Objects.requireNonNull(sync, "sync");
        this.ipAlts = Objects.requireNonNull(ipAlts, "ipAlts");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.events = Objects.requireNonNull(events, "events");
        this.history = Objects.requireNonNull(history, "history");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public Result<Outcome, ModerationError> banIp(
            PlayerRef actor, Target target, String rawDuration, Optional<String> reason) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(rawDuration, "rawDuration");
        Objects.requireNonNull(reason, "reason");
        if (ipAlts.isRelay(target.ip())) {
            notifier.send(actor, ModerationMessageKey.BANIP_SHARED_ADDRESS, Map.of("ip", target.ip()));
            return Result.err(ModerationError.SHARED_ADDRESS);
        }
        Instant now = clock.instant();
        Optional<Duration> span = SanctionDuration.parse(rawDuration).duration();
        IpBan ban = new IpBan(target.ip(), span.map(now::plus), reason, target.uuid(), Issuer.of(actor), now);
        Predicate<IpBan> longer = GuardedWrite.outlasting(ban.until(), IpBan::until);
        if (GuardedWrite.store(GuardedWrite.ipBan(repository, ban), now, longer)
                instanceof GuardedWrite.Kept<IpBan> kept) {
            audit.ipBanned(
                    actor,
                    target.ip(),
                    target.uuid(),
                    span.map(SanctionDuration::format),
                    false,
                    SanctionStrength.HELD);
            GuardedWrite.tellIpBanKept(notifier, actor, kept.running(), now);
            return Result.err(ModerationError.LONGER_BAN_RUNNING);
        }
        history.banIp(actor, target.uuid(), target.ip(), reason, span.map(now::plus));
        IpBanKick.kickEveryoneOn(ban, Optional.of(actor.uuid()), guard, sanctions, notifier);
        List<UUID> alts = ipAlts.onAddress(target.ip(), target.uuid().orElse(NO_UUID));
        events.publish(new PlayerIpBanned(ban));
        events.publish(new AltDetected(target.uuid().orElse(NO_UUID), target.ip(), alts, true));
        audit.ipBanned(actor, target.ip(), target.uuid(), span.map(SanctionDuration::format), true, reason);
        audit.altDetected(target.uuid().orElse(NO_UUID), target.ip(), alts, true);
        notify(actor, target, alts);
        sync.ipBanChanged(target.ip());
        return Result.ok(new Outcome(ban, alts));
    }

    private void notify(PlayerRef actor, Target target, List<UUID> alts) {
        notifier.send(actor, ModerationMessageKey.BANIP_APPLIED, Map.of("ip", target.ip()));
        if (!alts.isEmpty()) {
            notifier.send(
                    actor, ModerationMessageKey.BANIP_ALTS_DETECTED, Map.of("count", Integer.toString(alts.size())));
        }
    }

    private static final UUID NO_UUID = new UUID(0L, 0L);

    public record Target(String ip, Optional<UUID> uuid) {

        public Target {
            Objects.requireNonNull(ip, "ip");
            Objects.requireNonNull(uuid, "uuid");
            if (ip.isBlank()) {
                throw new IllegalArgumentException("banned ip must not be blank");
            }
        }
    }

    public record Outcome(IpBan ban, List<UUID> alts) {

        public Outcome {
            Objects.requireNonNull(ban, "ban");
            alts = List.copyOf(Objects.requireNonNull(alts, "alts"));
        }
    }
}
