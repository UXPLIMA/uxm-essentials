package com.uxplima.uxmessentials.presence.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.presence.application.port.PresenceAudience;
import com.uxplima.uxmessentials.presence.application.port.PresenceStore;
import com.uxplima.uxmessentials.presence.domain.PresenceMessageKey;
import com.uxplima.uxmessentials.presence.domain.event.ReturnedFromAfk;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class ClearAfkOnActivity {

    private final PresenceStore store;
    private final PresenceAudience audience;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final Clock clock;

    public ClearAfkOnActivity(
            PresenceStore store,
            PresenceAudience audience,
            Notifier notifier,
            DomainEventPublisher events,
            Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.audience = Objects.requireNonNull(audience, "audience");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void recordActivity(PlayerRef who) {
        Objects.requireNonNull(who, "who");
        boolean wasAfk = store.current(who).afk();
        store.update(who, presence -> presence.cleared(clock.instant()));
        if (wasAfk) {
            announceReturn(who);
        }
    }

    private void announceReturn(PlayerRef who) {
        events.publish(new ReturnedFromAfk(who, clock.instant()));
        notifier.send(who, PresenceMessageKey.AFK_RETURNED);
        Map<String, String> placeholders = Map.of("player", who.name());
        audience.online().stream()
                .filter(viewer -> !viewer.equals(who))
                .forEach(viewer -> notifier.send(viewer, PresenceMessageKey.AFK_BROADCAST_BACK, placeholders));
    }
}
