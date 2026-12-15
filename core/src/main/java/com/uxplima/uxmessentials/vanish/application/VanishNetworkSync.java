package com.uxplima.uxmessentials.vanish.application;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vanish.application.port.NetworkVanishStore;
import com.uxplima.uxmessentials.vanish.application.port.VanishBus;
import com.uxplima.uxmessentials.vanish.application.port.VanishStore;
import com.uxplima.uxmessentials.vanish.application.port.VanishView;
import com.uxplima.uxmessentials.vanish.domain.VanishLevel;

public final class VanishNetworkSync implements VanishBus.Listener {

    private final NetworkVanishStore network;
    private final VanishStore store;
    private final VanishView view;
    private final VanishBus bus;
    private final PlayerLookup players;
    private final Scheduler scheduler;

    public VanishNetworkSync(
            NetworkVanishStore network,
            VanishStore store,
            VanishView view,
            VanishBus bus,
            PlayerLookup players,
            Scheduler scheduler) {
        this.network = Objects.requireNonNull(network, "network");
        this.store = Objects.requireNonNull(store, "store");
        this.view = Objects.requireNonNull(view, "view");
        this.bus = Objects.requireNonNull(bus, "bus");
        this.players = Objects.requireNonNull(players, "players");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
    }

    @Override
    public void changed(String origin, long run, long sequence, VanishSync change) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(change, "change");
        if (!network.apply(origin, run, sequence, change)) {
            return;
        }
        PlayerRef target = new PlayerRef(change.player(), change.playerName());
        scheduler.onEntity(target, () -> reconcileOnline(target, change));
    }

    @Override
    public void departed(String origin, long run, long sequence, UUID player) {
        network.depart(origin, run, sequence, player);
    }

    @Override
    public void pinged(String origin, long run, VanishBus.PeerRun kind) {
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(kind, "kind");
        network.heartbeat(origin, run, kind == VanishBus.PeerRun.NEW_RUN);
        if (kind != VanishBus.PeerRun.SAME_RUN) {
            scheduler.onGlobal(this::announceLocal);
        }
    }

    private void reconcileOnline(PlayerRef target, VanishSync change) {
        if (change.vanished()) {
            store.vanish(target.uuid(), change.level());
            view.hide(target, change.level());
        } else {
            store.reveal(target.uuid());
            view.reveal(target);
        }
    }

    private void announceLocal() {
        for (UUID hidden : store.vanished()) {
            Optional<VanishLevel> level = store.levelOf(hidden);
            Optional<PlayerRef> who = players.findByUuid(hidden);
            if (level.isPresent() && who.isPresent()) {
                bus.publish(VanishSync.vanished(who.get(), level.get()));
            }
        }
    }
}
