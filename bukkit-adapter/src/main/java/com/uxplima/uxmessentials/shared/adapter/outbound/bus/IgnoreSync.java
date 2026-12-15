package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.Objects;

import com.uxplima.uxmessentials.messaging.application.port.IgnoreStore;
import com.uxplima.uxmessentials.messaging.domain.IgnoreList;
import com.uxplima.uxmessentials.messaging.domain.IgnoreScope;
import com.uxplima.uxmessentials.persistence.messaging.CachedIgnoreStore;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.network.IgnoreChanged;
import com.uxplima.uxmessentials.shared.network.NetworkMessage;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class IgnoreSync {

    private IgnoreSync() {}

    public static IgnoreStore store(CachedIgnoreStore delegate, BusPublisher bus) {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(bus, "bus");
        return new Broadcasting(delegate, bus);
    }

    public static RemoteSyncListener listener(CachedIgnoreStore cache) {
        Objects.requireNonNull(cache, "cache");
        return message -> {
            if (message instanceof IgnoreChanged changed) {
                cache.invalidateOwner(changed.owner());
            }
        };
    }

    private static final class Broadcasting implements IgnoreStore {

        private final IgnoreStore delegate;
        private final BusPublisher bus;

        Broadcasting(IgnoreStore delegate, BusPublisher bus) {
            this.delegate = delegate;
            this.bus = bus;
        }

        @Override
        public IgnoreList load(PlayerRef owner) {
            return delegate.load(owner);
        }

        @Override
        public void ignore(PlayerRef owner, PlayerRef ignored, IgnoreScope scope) {
            delegate.ignore(owner, ignored, scope);
            announce(owner);
        }

        @Override
        public void unignore(PlayerRef owner, PlayerRef ignored) {
            delegate.unignore(owner, ignored);
            announce(owner);
        }

        private void announce(PlayerRef owner) {
            NetworkMessage frame = new IgnoreChanged(bus.serverId(), owner.uuid());
            bus.publish(frame);
        }
    }
}
