package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.moderation.application.port.JailLocationStore;
import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.StoredJail;
import com.uxplima.uxmessentials.moderation.domain.event.JailLocationRemoved;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class DelJail {

    private final JailLocationStore store;
    private final Notifier notifier;
    private final ModerationAudit audit;
    private final DomainEventPublisher events;
    private final Clock clock;

    public DelJail(
            JailLocationStore store,
            Notifier notifier,
            ModerationAudit audit,
            DomainEventPublisher events,
            Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void delete(PlayerRef actor, String rawName) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(rawName, "rawName");
        String name = StoredJail.normalise(rawName);
        if (!store.delete(name)) {
            notifier.send(actor, ModerationMessageKey.DELJAIL_NOT_FOUND, Map.of("jail", name));
            return;
        }
        events.publish(new JailLocationRemoved(name, actor, clock.instant()));
        audit.jailLocationRemoved(actor, name);
        notifier.send(actor, ModerationMessageKey.DELJAIL_DELETED, Map.of("jail", name));
    }
}
