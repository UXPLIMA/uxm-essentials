package com.uxplima.uxmessentials.playerstate.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.PlayerEffects;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.playerstate.domain.event.Fed;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class Feed {

    private final PlayerEffects effects;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final Clock clock;

    public Feed(PlayerEffects effects, Notifier notifier, DomainEventPublisher events, Clock clock) {
        this.effects = Objects.requireNonNull(effects, "effects");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void feed(PlayerRef who) {
        feedFor(who, who);
    }

    public void feedFor(PlayerRef actor, PlayerRef subject) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(subject, "subject");
        effects.feed(subject);
        events.publish(new Fed(subject, actor, clock.instant()));
        if (actor.equals(subject)) {
            notifier.send(actor, PlayerstateMessageKey.FED);
            return;
        }
        notifier.send(actor, PlayerstateMessageKey.FED_OTHER, Map.of("player", subject.name()));
        notifier.send(subject, PlayerstateMessageKey.FED);
    }
}
