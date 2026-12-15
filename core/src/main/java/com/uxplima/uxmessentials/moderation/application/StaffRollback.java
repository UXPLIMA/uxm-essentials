package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.SanctionHistory;
import com.uxplima.uxmessentials.moderation.domain.Issuer;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.MuteState;
import com.uxplima.uxmessentials.moderation.domain.SanctionHistoryEntry;
import com.uxplima.uxmessentials.moderation.domain.TempbanState;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class StaffRollback {

    public static final int MAX_LIMIT = 500;

    private final SanctionHistory history;
    private final ModerationRepository repository;
    private final Unban unban;
    private final Unmute unmute;
    private final Notifier notifier;
    private final ModerationAudit audit;
    private final Clock clock;

    public StaffRollback(
            SanctionHistory history,
            ModerationRepository repository,
            Unban unban,
            Unmute unmute,
            Notifier notifier,
            ModerationAudit audit,
            Clock clock) {
        this.history = Objects.requireNonNull(history, "history");
        this.repository = Objects.requireNonNull(repository, "repository");
        this.unban = Objects.requireNonNull(unban, "unban");
        this.unmute = Objects.requireNonNull(unmute, "unmute");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public RollbackSummary rollback(PlayerRef actor, PlayerRef staff, int requested) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(staff, "staff");
        int limit = Math.min(requested, MAX_LIMIT);
        if (limit < requested) {
            notifier.send(
                    actor,
                    ModerationMessageKey.MOD_STAFFROLLBACK_CAPPED,
                    Map.of("requested", Integer.toString(requested), "limit", Integer.toString(limit)));
        }
        Instant now = clock.instant();
        List<SanctionHistoryEntry> rows = history.revocableByActor(staff.uuid(), limit);
        Set<UUID> unbanned = new HashSet<>();
        Set<UUID> unmuted = new HashSet<>();
        Set<UUID> cleared = new HashSet<>();
        int bans = 0;
        int mutes = 0;
        int warns = 0;
        for (SanctionHistoryEntry row : rows) {
            switch (row.action()) {
                case BAN -> bans += revokeBan(actor, staff, row.target(), now, unbanned);
                case MUTE -> mutes += revokeMute(actor, staff, row.target(), now, unmuted);
                case WARN -> warns += revokeWarns(actor, staff, row.target(), now, cleared);
                case UNBAN, UNMUTE, KICK -> {}
            }
        }
        RollbackSummary summary = new RollbackSummary(bans, mutes, warns);
        notify(actor, staff, summary);
        return summary;
    }

    private int revokeBan(PlayerRef actor, PlayerRef staff, UUID target, Instant now, Set<UUID> seen) {
        if (!seen.add(target)) {
            return 0;
        }
        PlayerRef ref = ref(target);
        if (repository.loadTempban(ref) instanceof TempbanState.Active active
                && active.isActiveAt(now)
                && issuedBy(active.issuer(), staff)) {
            unban.unban(actor, ref);
            return 1;
        }
        return 0;
    }

    private int revokeMute(PlayerRef actor, PlayerRef staff, UUID target, Instant now, Set<UUID> seen) {
        if (!seen.add(target)) {
            return 0;
        }
        PlayerRef ref = ref(target);
        MuteState mute = repository.loadMute(ref);
        if (mute.isActiveAt(now) && issuedBy(muteIssuer(mute), staff)) {
            unmute.unmute(actor, ref);
            return 1;
        }
        return 0;
    }

    private int revokeWarns(PlayerRef actor, PlayerRef staff, UUID target, Instant now, Set<UUID> seen) {
        if (!seen.add(target)) {
            return 0;
        }
        PlayerRef ref = ref(target);
        boolean staffWarnActive = repository.warns(ref, now).stream().anyMatch(warn -> issuedBy(warn.issuer(), staff));
        if (!staffWarnActive) {
            return 0;
        }
        int removed = repository.clearWarnsByActor(ref, staff);
        audit.clearedWarns(actor, ref, true, removed);
        return 1;
    }

    private static boolean issuedBy(Issuer issuer, PlayerRef staff) {
        return issuer.uuid().filter(staff.uuid()::equals).isPresent();
    }

    private static Issuer muteIssuer(MuteState mute) {
        return switch (mute) {
            case MuteState.Permanent permanent -> permanent.issuer();
            case MuteState.Timed timed -> timed.issuer();
            case MuteState.None none -> Issuer.console("");
        };
    }

    private void notify(PlayerRef actor, PlayerRef staff, RollbackSummary summary) {
        if (summary.total() == 0) {
            notifier.send(actor, ModerationMessageKey.MOD_STAFFROLLBACK_NONE, Map.of("staff", staff.name()));
            return;
        }
        notifier.send(
                actor,
                ModerationMessageKey.MOD_STAFFROLLBACK_SUMMARY,
                Map.of(
                        "staff", staff.name(),
                        "bans", Integer.toString(summary.bans()),
                        "mutes", Integer.toString(summary.mutes()),
                        "warns", Integer.toString(summary.warns()),
                        "total", Integer.toString(summary.total())));
    }

    private PlayerRef ref(UUID target) {
        PlayerRef key = new PlayerRef(target, target.toString());
        return repository.seen(key).map(record -> record.player()).orElse(key);
    }

    public record RollbackSummary(int bans, int mutes, int warns) {

        public int total() {
            return bans + mutes + warns;
        }
    }
}
