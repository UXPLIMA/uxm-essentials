package com.uxplima.uxmessentials.playerstate.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.PlayerStateStore;
import com.uxplima.uxmessentials.playerstate.application.port.StateReconciler;
import com.uxplima.uxmessentials.playerstate.domain.PlayerStateSnapshot;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.playerstate.domain.SpeedValue;
import com.uxplima.uxmessentials.playerstate.domain.event.SpeedChanged;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class SetSpeed {

    private final PlayerStateStore store;
    private final StateReconciler reconciler;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final Clock clock;

    public SetSpeed(
            PlayerStateStore store,
            StateReconciler reconciler,
            Notifier notifier,
            DomainEventPublisher events,
            Clock clock) {
        this.store = Objects.requireNonNull(store, "store");
        this.reconciler = Objects.requireNonNull(reconciler, "reconciler");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public void setWalk(PlayerRef actor, PlayerRef subject, SpeedValue value) {
        apply(actor, subject, value, SpeedChanged.Kind.WALK);
    }

    public void setFly(PlayerRef actor, PlayerRef subject, SpeedValue value) {
        apply(actor, subject, value, SpeedChanged.Kind.FLY);
    }

    public void setBoth(PlayerRef actor, PlayerRef subject, SpeedValue value) {
        apply(actor, subject, value, SpeedChanged.Kind.WALK);
        apply(actor, subject, value, SpeedChanged.Kind.FLY);
    }

    private void apply(PlayerRef actor, PlayerRef subject, SpeedValue value, SpeedChanged.Kind kind) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(value, "value");
        PlayerStateSnapshot updated = store.update(subject, current -> mutate(current, value, kind));
        reconciler.reconcile(subject, updated);
        events.publish(new SpeedChanged(subject, actor, kind, value, clock.instant()));
        notify(actor, subject, value, kind);
    }

    private static PlayerStateSnapshot mutate(PlayerStateSnapshot current, SpeedValue value, SpeedChanged.Kind kind) {
        return kind == SpeedChanged.Kind.WALK ? current.withWalkSpeed(value) : current.withFlySpeed(value);
    }

    private void notify(PlayerRef actor, PlayerRef subject, SpeedValue value, SpeedChanged.Kind kind) {
        String amount = formatScale(value.scale());
        boolean walk = kind == SpeedChanged.Kind.WALK;
        if (actor.equals(subject)) {
            notifier.send(
                    actor,
                    walk ? PlayerstateMessageKey.SPEED_WALK_SET : PlayerstateMessageKey.SPEED_FLY_SET,
                    Map.of("speed", amount));
            return;
        }
        notifier.send(
                actor,
                walk ? PlayerstateMessageKey.SPEED_WALK_SET_OTHER : PlayerstateMessageKey.SPEED_FLY_SET_OTHER,
                Map.of("speed", amount, "player", subject.name()));
        notifier.send(
                subject,
                walk ? PlayerstateMessageKey.SPEED_WALK_SET : PlayerstateMessageKey.SPEED_FLY_SET,
                Map.of("speed", amount));
    }

    private static String formatScale(double scale) {
        if (scale == Math.rint(scale)) {
            return Long.toString((long) scale);
        }
        return Double.toString(scale);
    }
}
