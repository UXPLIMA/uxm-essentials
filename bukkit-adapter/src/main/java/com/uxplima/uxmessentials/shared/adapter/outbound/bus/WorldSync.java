package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.shared.application.RecentIds;
import com.uxplima.uxmessentials.shared.network.WorldChanged;
import com.uxplima.uxmessentials.worlds.application.port.WorldRepository;
import com.uxplima.uxmessentials.worlds.domain.ManagedWorld;
import com.uxplima.uxmessentials.worlds.domain.NetworkWorld;
import com.uxplima.uxmessentials.worlds.domain.WorldName;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WorldSync {

    private WorldSync() {}

    public static WorldRepository repository(WorldRepository delegate, BusPublisher bus) {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(bus, "bus");
        return new Broadcasting(delegate, bus);
    }

    public static void announce(BusPublisher bus, String world) {
        Objects.requireNonNull(bus, "bus");
        Objects.requireNonNull(world, "world");
        bus.publish(new WorldChanged(bus.serverId(), UUID.randomUUID(), bus.serverId(), world));
    }

    public static RemoteSyncListener listener(Runnable reload) {
        Objects.requireNonNull(reload, "reload");
        RecentIds seen = new RecentIds();
        return message -> {
            if (message instanceof WorldChanged changed && seen.firstTime(changed.changeId())) {
                reload.run();
            }
        };
    }

    private static final class Broadcasting implements WorldRepository {

        private final WorldRepository delegate;
        private final BusPublisher bus;

        Broadcasting(WorldRepository delegate, BusPublisher bus) {
            this.delegate = delegate;
            this.bus = bus;
        }

        @Override
        public Optional<ManagedWorld> find(WorldName name) {
            return delegate.find(name);
        }

        @Override
        public List<ManagedWorld> all() {
            return delegate.all();
        }

        @Override
        public boolean exists(WorldName name) {
            return delegate.exists(name);
        }

        @Override
        public void save(ManagedWorld world) {
            delegate.save(world);
            announce(bus, world.name().value());
        }

        @Override
        public void delete(WorldName name) {
            delegate.delete(name);
            announce(bus, name.value());
        }

        @Override
        public List<NetworkWorld> network() {
            return delegate.network();
        }
    }
}
