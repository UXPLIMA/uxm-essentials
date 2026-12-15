package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.homes.application.port.HomeRepository;
import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomeSet;
import com.uxplima.uxmessentials.homes.domain.HomeSlot;
import com.uxplima.uxmessentials.persistence.homes.CachedHomeRepository;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.network.HomeChanged;
import com.uxplima.uxmessentials.shared.network.NetworkMessage;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class HomeSync {

    private HomeSync() {}

    public static HomeRepository repository(CachedHomeRepository delegate, BusPublisher bus) {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(bus, "bus");
        return new Broadcasting(delegate, bus);
    }

    public static RemoteSyncListener listener(CachedHomeRepository cache) {
        Objects.requireNonNull(cache, "cache");
        return message -> {
            if (message instanceof HomeChanged changed) {
                if (changed.owner().equals(PlayerRef.SYSTEM_UUID)) {
                    cache.invalidateAll();
                } else {
                    cache.invalidateOwner(changed.owner());
                }
            }
        };
    }

    public static NetworkMessage everyOwnerChanged(String originServer) {
        return new HomeChanged(originServer, PlayerRef.SYSTEM_UUID);
    }

    private static final class Broadcasting implements HomeRepository {

        private final HomeRepository delegate;
        private final BusPublisher bus;

        Broadcasting(HomeRepository delegate, BusPublisher bus) {
            this.delegate = delegate;
            this.bus = bus;
        }

        @Override
        public HomeSet load(PlayerRef owner) {
            return delegate.load(owner);
        }

        @Override
        public int count(PlayerRef owner) {
            return delegate.count(owner);
        }

        @Override
        public Optional<Home> findSlot(PlayerRef owner, HomeSlot slot) {
            return delegate.findSlot(owner, slot);
        }

        @Override
        public void save(Home home) {
            delegate.save(home);
            announce(home.owner());
        }

        @Override
        public void deleteSlot(PlayerRef owner, HomeSlot slot) {
            delegate.deleteSlot(owner, slot);
            announce(owner);
        }

        @Override
        public void deleteAll(PlayerRef owner) {
            delegate.deleteAll(owner);
            announce(owner);
        }

        @Override
        public Optional<List<Home>> peek(PlayerRef owner) {
            return delegate.peek(owner);
        }

        private void announce(PlayerRef owner) {
            NetworkMessage frame = new HomeChanged(bus.serverId(), owner.uuid());
            bus.publish(frame);
        }
    }
}
