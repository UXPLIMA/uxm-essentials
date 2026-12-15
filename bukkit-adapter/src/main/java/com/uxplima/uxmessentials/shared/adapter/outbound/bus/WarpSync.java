package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.persistence.warps.CachedWarpRepository;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.network.WarpChanged;
import com.uxplima.uxmessentials.warps.application.port.WarpRepository;
import com.uxplima.uxmessentials.warps.domain.Warp;
import com.uxplima.uxmessentials.warps.domain.WarpName;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class WarpSync {

    private WarpSync() {}

    public static WarpRepository repository(CachedWarpRepository delegate, BusPublisher bus) {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(bus, "bus");
        return new Broadcasting(delegate, bus);
    }

    public static RemoteSyncListener listener(CachedWarpRepository cache, Scheduler scheduler) {
        Objects.requireNonNull(cache, "cache");
        Objects.requireNonNull(scheduler, "scheduler");
        return message -> {
            if (message instanceof WarpChanged) {
                scheduler.async(() -> cache.reloadAll());
            }
        };
    }

    private static final class Broadcasting implements WarpRepository {

        private final WarpRepository delegate;
        private final BusPublisher bus;

        Broadcasting(WarpRepository delegate, BusPublisher bus) {
            this.delegate = delegate;
            this.bus = bus;
        }

        @Override
        public Optional<Warp> find(WarpName name) {
            return delegate.find(name);
        }

        @Override
        public List<Warp> all() {
            return delegate.all();
        }

        @Override
        public boolean exists(WarpName name) {
            return delegate.exists(name);
        }

        @Override
        public void save(Warp warp) {
            delegate.save(warp);
            announce(warp.name());
        }

        @Override
        public void delete(WarpName name) {
            delegate.delete(name);
            announce(name);
        }

        @Override
        public void rate(WarpName name, java.util.UUID player, double rating) {
            delegate.rate(name, player, rating);
        }

        @Override
        public double averageRating(WarpName name) {
            return delegate.averageRating(name);
        }

        private void announce(WarpName name) {
            bus.publish(new WarpChanged(bus.serverId(), name.value()));
        }
    }
}
