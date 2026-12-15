package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.invrollback.application.port.PendingRestores;
import com.uxplima.uxmessentials.invrollback.domain.Snapshot;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.network.InventoryRestoreKept;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RestoreSync {

    private RestoreSync() {}

    public static PendingRestores pendingRestores(PendingRestores delegate, BusPublisher bus, Logger log) {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(log, "log");
        return new Announcing(delegate, bus, log);
    }

    public static RemoteSyncListener listener(Consumer<PlayerRef> applyKept, PlayerLookup players) {
        Objects.requireNonNull(applyKept, "applyKept");
        Objects.requireNonNull(players, "players");
        return message -> {
            if (message instanceof InventoryRestoreKept kept && players.isOnline(kept.player())) {
                players.findByUuid(kept.player()).ifPresent(applyKept);
            }
        };
    }

    private static final class Announcing implements PendingRestores {

        private final PendingRestores delegate;
        private final BusPublisher bus;
        private final Logger log;

        Announcing(PendingRestores delegate, BusPublisher bus, Logger log) {
            this.delegate = delegate;
            this.bus = bus;
            this.log = log;
        }

        @Override
        public void keep(UUID player, Snapshot snapshot) {
            delegate.keep(player, snapshot);
            try {
                bus.publish(new InventoryRestoreKept(bus.serverId(), player));
            } catch (RuntimeException failure) {
                log.error("failed to announce the kept inventory restore of player " + player, failure);
            }
        }

        @Override
        public List<Snapshot> take(UUID player) {
            return delegate.take(player);
        }
    }
}
