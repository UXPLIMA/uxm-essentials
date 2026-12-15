package com.uxplima.uxmessentials.moderation.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.moderation.application.port.JailLocationStore;
import com.uxplima.uxmessentials.moderation.application.port.ModerationAudit;
import com.uxplima.uxmessentials.moderation.domain.ModerationMessageKey;
import com.uxplima.uxmessentials.moderation.domain.StoredJail;
import com.uxplima.uxmessentials.moderation.domain.event.JailLocationDefined;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Position;

public final class SetJail {

    private final JailLocationStore store;
    private final Notifier notifier;
    private final ModerationAudit audit;
    private final DomainEventPublisher events;
    private final Clock clock;
    private final Optional<String> localServer;

    public SetJail(
            JailLocationStore store,
            Notifier notifier,
            ModerationAudit audit,
            DomainEventPublisher events,
            Clock clock,
            Optional<String> localServer) {
        this.store = Objects.requireNonNull(store, "store");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.localServer = Objects.requireNonNull(localServer, "localServer");
    }

    public void set(PlayerRef actor, String rawName, Position at) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(rawName, "rawName");
        Objects.requireNonNull(at, "at");
        StoredJail jail = localServer
                .map(server -> StoredJail.of(rawName, at, server))
                .orElseGet(() -> StoredJail.of(rawName, at));
        store.save(jail);
        events.publish(new JailLocationDefined(jail.name(), actor, clock.instant()));
        audit.jailLocationDefined(actor, jail.name());
        notifier.send(actor, ModerationMessageKey.SETJAIL_SAVED, Map.of("jail", jail.name()));
    }
}
