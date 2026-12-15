package com.uxplima.uxmessentials.moderation.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.application.port.ModerationRepository;
import com.uxplima.uxmessentials.moderation.application.port.SanctionBroadcast;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class Lockdown {

    private final ModerationRepository repository;
    private final Notifier notifier;
    private final SanctionBroadcast broadcast;
    private final ModerationAudit audit;

    public Lockdown(
            ModerationRepository repository, Notifier notifier, SanctionBroadcast broadcast, ModerationAudit audit) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.broadcast = Objects.requireNonNull(broadcast, "broadcast");
        this.audit = Objects.requireNonNull(audit, "audit");
    }

    public void setLockdown(PlayerRef actor, boolean enabled) {
        Objects.requireNonNull(actor, "actor");
        repository.setLockedDown(enabled);
        ModerationMessageKey publicKey =
                enabled ? ModerationMessageKey.MOD_LOCKDOWN_ENABLED : ModerationMessageKey.MOD_LOCKDOWN_DISABLED;
        ModerationMessageKey selfKey = enabled
                ? ModerationMessageKey.MOD_LOCKDOWN_ENABLED_SELF
                : ModerationMessageKey.MOD_LOCKDOWN_DISABLED_SELF;
        notifier.send(actor, selfKey);
        broadcast.announce(publicKey, Map.of("actor", actor.name()));
        audit.lockdown(actor.uuid(), enabled);
    }

    public boolean isLockedDown() {
        return repository.isLockedDown();
    }
}
