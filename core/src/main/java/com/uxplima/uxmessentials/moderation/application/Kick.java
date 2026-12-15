package com.uxplima.uxmessentials.moderation.application;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.application.port.SanctionBroadcast;
import com.uxplima.uxmessentials.moderation.application.port.SanctionSync;
import com.uxplima.uxmessentials.moderation.application.port.Sanctions;
import com.uxplima.uxmessentials.moderation.domain.DrawnReason;
import com.uxplima.uxmessentials.moderation.domain.ModerationError;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public final class Kick {

    private final Sanctions sanctions;
    private final ModerationGuard guard;
    private final Notifier notifier;
    private final ModerationAudit audit;
    private final SanctionHistoryRecorder history;
    private final SanctionBroadcast broadcast;
    private final NetworkPresence presence;
    private final LiveTargetCheck live;
    private final SanctionSync sync;

    public Kick(
            Sanctions sanctions,
            ModerationGuard guard,
            Notifier notifier,
            ModerationAudit audit,
            SanctionHistoryRecorder history,
            SanctionBroadcast broadcast,
            NetworkPresence presence) {
        this(sanctions, guard, notifier, audit, history, broadcast, presence, SanctionSync.NONE);
    }

    public Kick(
            Sanctions sanctions,
            ModerationGuard guard,
            Notifier notifier,
            ModerationAudit audit,
            SanctionHistoryRecorder history,
            SanctionBroadcast broadcast,
            NetworkPresence presence,
            SanctionSync sync) {
        this.sanctions = Objects.requireNonNull(sanctions, "sanctions");
        this.guard = Objects.requireNonNull(guard, "guard");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.history = Objects.requireNonNull(history, "history");
        this.broadcast = Objects.requireNonNull(broadcast, "broadcast");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.live = new LiveTargetCheck(presence);
        this.sync = Objects.requireNonNull(sync, "sync");
    }

    public Result<Unit, ModerationError> kick(
            PlayerRef actor, PlayerRef target, Optional<String> reason, boolean silent) {
        return kick(actor, actor, target, reason, Optional.empty(), silent);
    }

    Result<Unit, ModerationError> kick(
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
        Objects.requireNonNull(drawn, "drawn");
        Optional<String> elsewhere = live.elsewhere(target);
        if (elsewhere.isEmpty() && !presence.isOnline(target.uuid())) {
            notifier.send(told, ModerationMessageKey.KICK_OFFLINE, Map.of("player", target.name()));
            return Result.err(ModerationError.TARGET_OFFLINE);
        }
        if (guard.isExempt(target)) {
            audit.kicked(actor, target, false, reason);
            notifier.send(told, ModerationError.TARGET_EXEMPT.messageKey());
            return Result.err(ModerationError.TARGET_EXEMPT);
        }
        if (elsewhere.isPresent()) {
            sync.kickElsewhere(target, elsewhere.get(), reason);
        } else {
            MessageKey key = ModerationMessageKey.KICK_KICKED;
            sanctions.kick(target, key, notifier.render(target, key, Map.of("reason", reason.orElse(""))));
        }
        history.kick(actor, target, reason, drawn);
        audit.kicked(actor, target, true, reason);
        notifier.send(told, ModerationMessageKey.KICK_APPLIED, Map.of("player", target.name()));
        if (!silent) {
            broadcast.announce(
                    ModerationMessageKey.MOD_BROADCAST_KICK,
                    Map.of("actor", actor.name(), "target", target.name(), "reason", reason.orElse("")),
                    drawn);
        }
        return Result.ok();
    }
}
