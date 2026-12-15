package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.persistence.playerwarps.CachedPlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.RentArchiveCursor;
import com.uxplima.uxmessentials.playerwarps.application.port.RentReminderCandidate;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.RatingSummary;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.network.NetworkMessage;
import com.uxplima.uxmessentials.shared.network.PlayerWarpChanged;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PlayerWarpSync {

    private PlayerWarpSync() {}

    public static PlayerWarpRepository repository(CachedPlayerWarpRepository delegate, BusPublisher bus) {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(bus, "bus");
        return new Broadcasting(delegate, bus);
    }

    public static RemoteSyncListener listener(CachedPlayerWarpRepository cache) {
        Objects.requireNonNull(cache, "cache");
        return message -> {
            if (message instanceof PlayerWarpChanged changed) {
                cache.invalidateOwner(changed.owner());
            }
        };
    }

    private static final class Broadcasting implements PlayerWarpRepository {

        private final PlayerWarpRepository delegate;
        private final BusPublisher bus;

        Broadcasting(PlayerWarpRepository delegate, BusPublisher bus) {
            this.delegate = delegate;
            this.bus = bus;
        }

        @Override
        public Optional<PlayerWarp> findByName(PlayerWarpName name) {
            return delegate.findByName(name);
        }

        @Override
        public Optional<PlayerWarp> findById(PlayerWarpId id) {
            return delegate.findById(id);
        }

        @Override
        public List<PlayerWarp> ownedBy(PlayerRef owner) {
            return delegate.ownedBy(owner);
        }

        @Override
        public List<PlayerWarp> all() {
            return delegate.all();
        }

        @Override
        public List<PlayerWarp> publicOwnedBy(PlayerRef owner) {
            return delegate.publicOwnedBy(owner);
        }

        @Override
        public int count(PlayerRef owner) {
            return delegate.count(owner);
        }

        @Override
        public boolean existsByName(PlayerWarpName name) {
            return delegate.existsByName(name);
        }

        @Override
        public PlayerWarpId save(PlayerWarp warp) {
            PlayerWarpId id = delegate.save(warp);
            announce(warp.owner());
            return id;
        }

        @Override
        public void deleteById(PlayerWarpId id) {
            Optional<PlayerWarp> existing = delegate.findById(id);
            delegate.deleteById(id);
            existing.ifPresent(warp -> announce(warp.owner()));
        }

        @Override
        public Optional<List<PlayerWarp>> peekOwned(PlayerRef owner) {
            return delegate.peekOwned(owner);
        }

        @Override
        public void recordVisit(PlayerWarpId id) {
            delegate.recordVisit(id);
        }

        @Override
        public void updateRating(PlayerWarpId id, RatingSummary summary) {
            delegate.updateRating(id, summary);
        }

        @Override
        public void refreshFavouriteCount(PlayerWarpId id) {
            delegate.refreshFavouriteCount(id);
        }

        @Override
        public List<PlayerWarp> dueForRent(Instant now, int limit) {
            return delegate.dueForRent(now, limit);
        }

        @Override
        public List<PlayerWarp> suspendedForRent(int limit) {
            return delegate.suspendedForRent(limit);
        }

        @Override
        public List<PlayerWarp> archivedForRent(Instant cutoff, Optional<RentArchiveCursor> after, int limit) {
            return delegate.archivedForRent(cutoff, after, limit);
        }

        @Override
        public boolean deleteIfArchivedForRent(PlayerWarpId id, Instant cutoff) {
            Optional<PlayerWarp> existing = delegate.findById(id);
            boolean deleted = delegate.deleteIfArchivedForRent(id, cutoff);
            if (deleted) {
                existing.ifPresent(warp -> announce(warp.owner()));
            }
            return deleted;
        }

        @Override
        public List<RentReminderCandidate> remindableForRent(Instant now, Instant horizon, int maxStage, int limit) {
            return delegate.remindableForRent(now, horizon, maxStage, limit);
        }

        @Override
        public void markRentReminded(PlayerWarpId id, int stage) {
            delegate.markRentReminded(id, stage);
        }

        private void announce(PlayerRef owner) {
            NetworkMessage frame = new PlayerWarpChanged(bus.serverId(), owner.uuid());
            bus.publish(frame);
        }
    }
}
