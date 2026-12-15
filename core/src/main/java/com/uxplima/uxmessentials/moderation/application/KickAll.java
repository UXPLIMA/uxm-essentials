package com.uxplima.uxmessentials.moderation.application;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public final class KickAll {

    private final Sanctions sanctions;
    private final ModerationGuard guard;
    private final Notifier notifier;
    private final ModerationAudit audit;
    private final SanctionHistoryRecorder history;
    private final Scheduler scheduler;
    private final Logger log;

    public KickAll(
            Sanctions sanctions,
            ModerationGuard guard,
            Notifier notifier,
            ModerationAudit audit,
            SanctionHistoryRecorder history,
            Scheduler scheduler,
            Logger log) {
        this.sanctions = Objects.requireNonNull(sanctions, "sanctions");
        this.guard = Objects.requireNonNull(guard, "guard");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.history = Objects.requireNonNull(history, "history");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.log = Objects.requireNonNull(log, "log");
    }

    public List<PlayerRef> online() {
        return List.copyOf(sanctions.onlinePlayers());
    }

    public int kickAll(PlayerRef actor, Optional<String> reason) {
        return kickAll(actor, sanctions.onlinePlayers(), reason);
    }

    public int kickAll(PlayerRef actor, Collection<PlayerRef> targets, Optional<String> reason) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(targets, "targets");
        Objects.requireNonNull(reason, "reason");
        MessageKey key = ModerationMessageKey.KICK_KICKED;
        List<PlayerRef> kicked = new ArrayList<>();
        for (PlayerRef target : targets) {
            if (target.equals(actor) || guard.isExempt(target)) {
                continue;
            }
            sanctions.kick(target, key, notifier.render(target, key, Map.of("reason", reason.orElse(""))));
            kicked.add(target);
        }
        audit.kickedAll(actor, kicked.size(), reason);
        notifier.send(actor, ModerationMessageKey.KICKALL_APPLIED, Map.of("count", Integer.toString(kicked.size())));
        if (!kicked.isEmpty()) {
            List<PlayerRef> rows = List.copyOf(kicked);
            scheduler.async(() -> record(actor, rows, reason));
        }
        return kicked.size();
    }

    private void record(PlayerRef actor, List<PlayerRef> kicked, Optional<String> reason) {
        try {
            history.kicks(actor, kicked, reason);
        } catch (RuntimeException failure) {
            log.error("event=kickall_history_failed actor=" + actor.name() + " kicked=" + kicked.size(), failure);
        }
    }
}
