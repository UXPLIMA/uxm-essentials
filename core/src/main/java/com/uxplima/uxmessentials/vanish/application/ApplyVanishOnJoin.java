package com.uxplima.uxmessentials.vanish.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.uxplima.uxmessentials.shared.application.port.NetworkPresence;
import com.uxplima.uxmessentials.shared.domain.OnlinePlayer;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.port.VanishBus;
import com.uxplima.uxmessentials.vanish.application.port.VanishLevelResolver;
import com.uxplima.uxmessentials.vanish.application.port.VanishStore;
import com.uxplima.uxmessentials.vanish.application.port.VanishView;
import com.uxplima.uxmessentials.vanish.domain.StoredVanish;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;

public final class ApplyVanishOnJoin {

    private final JoinVanishReconciler reconciler;
    private final ToggleVanish toggleVanish;
    private final SetVanishLevel setVanishLevel;
    private final RememberVanish remember;
    private final VanishStore store;
    private final VanishView view;
    private final VanishLevelResolver levels;
    private final VanishBus bus;
    private final NetworkPresence presence;
    private final Clock clock;
    private final Duration hopWindow;
    private final Set<UUID> provisional = ConcurrentHashMap.newKeySet();

    public ApplyVanishOnJoin(
            JoinVanishReconciler reconciler,
            ToggleVanish toggleVanish,
            SetVanishLevel setVanishLevel,
            RememberVanish remember,
            VanishStore store,
            VanishView view,
            VanishLevelResolver levels,
            VanishBus bus,
            NetworkPresence presence,
            Clock clock,
            Duration hopWindow) {
        this.reconciler = Objects.requireNonNull(reconciler, "reconciler");
        this.toggleVanish = Objects.requireNonNull(toggleVanish, "toggleVanish");
        this.setVanishLevel = Objects.requireNonNull(setVanishLevel, "setVanishLevel");
        this.remember = Objects.requireNonNull(remember, "remember");
        this.store = Objects.requireNonNull(store, "store");
        this.view = Objects.requireNonNull(view, "view");
        this.levels = Objects.requireNonNull(levels, "levels");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.hopWindow = Objects.requireNonNull(hopWindow, "hopWindow");
    }

    public boolean join(
            PlayerRef joiner, Optional<StoredVanish> stored, Instant readAt, boolean persist, boolean joinVanished) {
        Objects.requireNonNull(joiner, "joiner");
        Objects.requireNonNull(stored, "stored");
        Objects.requireNonNull(readAt, "readAt");
        provisional.remove(joiner.uuid());
        reconciler.reconcile(joiner.uuid(), carried(joiner.uuid(), stored, readAt, persist));
        settle(joiner, joinVanished);
        boolean vanished = store.isVanished(joiner.uuid());
        afterDecision(joiner, stored, vanished);
        return vanished;
    }

    public boolean joinUnread(PlayerRef joiner, boolean joinVanished, boolean canVanish) {
        Objects.requireNonNull(joiner, "joiner");
        provisional.remove(joiner.uuid());
        reconciler.reconcile(joiner.uuid(), Optional.empty());
        if (canVanish && !joinVanished && !store.isVanished(joiner.uuid())) {
            VanishLevel level = levels.useLevel(joiner);
            store.vanish(joiner.uuid(), level);
            view.hide(joiner, level);
            provisional.add(joiner.uuid());
            return true;
        }
        settle(joiner, joinVanished);
        return store.isVanished(joiner.uuid());
    }

    public boolean lateLoad(PlayerRef joiner, Optional<StoredVanish> stored, boolean persist) {
        Objects.requireNonNull(joiner, "joiner");
        Objects.requireNonNull(stored, "stored");
        boolean wasProvisional = provisional.remove(joiner.uuid());
        if (remember.changedHere(joiner.uuid()) || (store.isVanished(joiner.uuid()) && !wasProvisional)) {
            return store.isVanished(joiner.uuid());
        }
        Optional<StoredVanish> carried = carried(joiner.uuid(), stored, clock.instant(), persist);
        if (carried.isPresent()) {
            reconciler.reconcile(joiner.uuid(), carried);
            setVanishLevel.reapply(joiner);
        } else if (wasProvisional) {
            store.reveal(joiner.uuid());
            view.reveal(joiner);
            bus.publish(VanishSync.revealed(joiner));
        }
        boolean vanished = store.isVanished(joiner.uuid());
        afterDecision(joiner, stored, vanished);
        return vanished;
    }

    public void readFailed(PlayerRef joiner) {
        Objects.requireNonNull(joiner, "joiner");
        if (provisional.remove(joiner.uuid()) && !remember.changedHere(joiner.uuid())) {
            setVanishLevel.reapply(joiner);
        }
    }

    private void settle(PlayerRef joiner, boolean joinVanished) {
        if (joinVanished && !store.isVanished(joiner.uuid())) {
            toggleVanish.setVanished(joiner, true);
        } else {
            setVanishLevel.reapply(joiner);
        }
    }

    private Optional<StoredVanish> carried(
            UUID player, Optional<StoredVanish> stored, Instant readAt, boolean persist) {
        return stored.filter(
                state -> state.restores(persist, switching(player, state, readAt), clock.instant(), hopWindow));
    }

    private boolean switching(UUID player, StoredVanish state, Instant readAt) {
        String here = presence.localServer();
        Optional<OnlinePlayer> where = presence.find(player);
        if (where.isPresent() && !where.get().server().equals(here)) {
            return true;
        }
        boolean fromElsewhere =
                state.server().filter(server -> !server.equals(here)).isPresent();
        return fromElsewhere && state.seenWithin(readAt, hopWindow);
    }

    private void afterDecision(PlayerRef joiner, Optional<StoredVanish> stored, boolean vanished) {
        if (vanished) {
            remember.arrived(joiner.uuid());
        } else if (stored.filter(StoredVanish::vanished).isPresent()) {
            remember.clearStored(joiner.uuid());
        }
    }
}
