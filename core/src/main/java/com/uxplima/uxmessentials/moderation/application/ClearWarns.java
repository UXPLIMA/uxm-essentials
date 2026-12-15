package com.uxplima.uxmessentials.moderation.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ClearWarns {

    private final ModerationRepository repository;
    private final Notifier notifier;
    private final ModerationAudit audit;

    public ClearWarns(ModerationRepository repository, Notifier notifier, ModerationAudit audit) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    public void clear(PlayerRef actor, PlayerRef target) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(target, "target");
        int removed = repository.clearWarns(target);
        if (removed == 0) {
            notifier.send(actor, ModerationMessageKey.UNWARN_NONE, Map.of("player", target.name()));
            audit.clearedWarns(actor, target, false, 0);
            return;
        }
        notifier.send(
                actor,
                ModerationMessageKey.UNWARN_CLEARED,
                Map.of("player", target.name(), "count", Integer.toString(removed)));
        audit.clearedWarns(actor, target, true, removed);
    }
}
