package com.uxplima.uxmessentials.communication.application;

import java.time.Clock;
import java.util.Objects;

import com.uxplima.uxmessentials.communication.application.port.BroadcastOptOutStore;
import com.uxplima.uxmessentials.communication.domain.CommunicationMessageKey;
import com.uxplima.uxmessentials.communication.domain.event.BroadcastOptOutToggled;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.SharedMessageKey;

public final class BroadcastOptOut {

    private final BroadcastOptOutStore store;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final Clock clock;

    public BroadcastOptOut(BroadcastOptOutStore store, Notifier notifier, DomainEventPublisher events, Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public boolean toggle(PlayerRef player) {
        Objects.requireNonNull(player, "player");
        if (!store.ready(player)) {
            notifier.send(player, SharedMessageKey.COMMAND_ERROR);
            return !store.receivesBroadcasts(player);
        }
        boolean optedOut = store.toggle(player);
        notifier.send(player, confirmation(optedOut));
        events.publish(new BroadcastOptOutToggled(player, optedOut, clock.instant()));
        return optedOut;
    }

    private static CommunicationMessageKey confirmation(boolean optedOut) {
        return optedOut ? CommunicationMessageKey.BROADCAST_TOGGLE_OFF : CommunicationMessageKey.BROADCAST_TOGGLE_ON;
    }
}
