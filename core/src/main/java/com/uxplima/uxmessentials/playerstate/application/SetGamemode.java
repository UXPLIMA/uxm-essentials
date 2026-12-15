package com.uxplima.uxmessentials.playerstate.application;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.playerstate.application.port.PlayerStateStore;
import com.uxplima.uxmessentials.playerstate.application.port.StateReconciler;
import com.uxplima.uxmessentials.playerstate.domain.GameModeRef;
import com.uxplima.uxmessentials.playerstate.domain.PlayerStateSnapshot;
import com.uxplima.uxmessentials.playerstate.domain.PlayerstateMessageKey;
import com.uxplima.uxmessentials.playerstate.domain.event.GameModeChanged;
import com.uxplima.uxmessentials.shared.application.message.Notifier;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class SetGamemode {

    private final PlayerStateStore store;
    private final StateReconciler reconciler;
    private final Notifier notifier;
    private final DomainEventPublisher events;
    private final Clock clock;

    public SetGamemode(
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

    public void set(PlayerRef who, GameModeRef mode) {
        setFor(who, who, mode);
    }

    public void setFor(PlayerRef actor, PlayerRef subject, GameModeRef mode) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(subject, "subject");
        Objects.requireNonNull(mode, "mode");
        PlayerStateSnapshot updated = store.update(subject, current -> current.withGameMode(mode));
        reconciler.reconcile(subject, updated);
        events.publish(new GameModeChanged(subject, actor, mode, clock.instant()));
        notify(actor, subject, mode);
    }

    private void notify(PlayerRef actor, PlayerRef subject, GameModeRef mode) {
        Map<String, String> modeName = Map.of("mode", mode.canonical());
        if (actor.equals(subject)) {
            notifier.send(actor, PlayerstateMessageKey.GAMEMODE_SET, modeName);
            return;
        }
        notifier.send(
                actor,
                PlayerstateMessageKey.GAMEMODE_SET_OTHER,
                Map.of("mode", mode.canonical(), "player", subject.name()));
        notifier.send(subject, PlayerstateMessageKey.GAMEMODE_SET, modeName);
    }
}
