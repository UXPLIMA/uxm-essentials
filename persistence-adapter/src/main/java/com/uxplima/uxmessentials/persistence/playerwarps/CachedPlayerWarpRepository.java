package com.uxplima.uxmessentials.persistence.playerwarps;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.persistence.runtime.ReadThroughCache;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpRepository;
import com.uxplima.uxmessentials.playerwarps.application.port.RentArchiveCursor;
import com.uxplima.uxmessentials.playerwarps.application.port.RentReminderCandidate;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarp;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpName;
import com.uxplima.uxmessentials.playerwarps.domain.RatingSummary;
import com.uxplima.uxmessentials.playerwarps.domain.WarpAccess;
import com.uxplima.uxmessentials.playerwarps.domain.WarpStatus;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CachedPlayerWarpRepository implements PlayerWarpRepository {

    private static final long DEFAULT_MAX_OWNERS = 10_000L;
    private static final Duration DEFAULT_TTL = Duration.ofMinutes(10);

    private final PlayerWarpRepository delegate;
    private final ReadThroughCache<UUID, Map<String, PlayerWarp>> cache;

    public CachedPlayerWarpRepository(PlayerWarpRepository delegate) {
        this(delegate, DEFAULT_MAX_OWNERS, DEFAULT_TTL);
    }

    public CachedPlayerWarpRepository(PlayerWarpRepository delegate, long maximumOwners, Duration ttl) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(ttl, "ttl");
        this.cache = ReadThroughCache.create(this::loadFresh, maximumOwners, ttl);
    }

    @Override
    public Optional<PlayerWarp> findByName(PlayerWarpName name) {
        Objects.requireNonNull(name, "name");
        return delegate.findByName(name);
    }

    @Override
    public Optional<PlayerWarp> findById(PlayerWarpId id) {
        Objects.requireNonNull(id, "id");
        return delegate.findById(id);
    }

    @Override
    public List<PlayerWarp> ownedBy(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        return List.copyOf(snapshot(owner).values());
    }

    @Override
    public List<PlayerWarp> publicOwnedBy(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        List<PlayerWarp> shown = new ArrayList<>();
        for (PlayerWarp warp : snapshot(owner).values()) {
            if (warp.status() == WarpStatus.ACTIVE && warp.access() == WarpAccess.PUBLIC) {
                shown.add(warp);
            }
        }
        return List.copyOf(shown);
    }

    @Override
    public List<PlayerWarp> all() {
        return delegate.all();
    }

    @Override
    public int count(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        return snapshot(owner).size();
    }

    @Override
    public boolean existsByName(PlayerWarpName name) {
        Objects.requireNonNull(name, "name");
        return delegate.existsByName(name);
    }

    @Override
    public PlayerWarpId save(PlayerWarp warp) {
        Objects.requireNonNull(warp, "warp");
        PlayerWarpId id = delegate.save(warp);
        cache.invalidate(warp.owner().uuid());
        return id;
    }

    @Override
    public void deleteById(PlayerWarpId id) {
        Objects.requireNonNull(id, "id");
        Optional<PlayerWarp> existing = delegate.findById(id);
        delegate.deleteById(id);
        existing.ifPresent(warp -> cache.invalidate(warp.owner().uuid()));
    }

    @Override
    public void recordVisit(PlayerWarpId id) {
        Objects.requireNonNull(id, "id");
        delegate.recordVisit(id);
    }

    @Override
    public void updateRating(PlayerWarpId id, RatingSummary summary) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(summary, "summary");
        delegate.updateRating(id, summary);
    }

    @Override
    public void refreshFavouriteCount(PlayerWarpId id) {
        Objects.requireNonNull(id, "id");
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
            existing.ifPresent(warp -> cache.invalidate(warp.owner().uuid()));
        }
        return deleted;
    }

    @Override
    public List<RentReminderCandidate> remindableForRent(Instant now, Instant horizon, int maxStage, int limit) {
        return delegate.remindableForRent(now, horizon, maxStage, limit);
    }

    @Override
    public void markRentReminded(PlayerWarpId id, int stage) {
        Objects.requireNonNull(id, "id");
        delegate.markRentReminded(id, stage);
    }

    @Override
    public Optional<List<PlayerWarp>> peekOwned(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        return cache.getIfPresent(owner.uuid()).map(byName -> List.copyOf(byName.values()));
    }

    public void invalidateAll() {
        cache.invalidateAll();
    }

    public void invalidateOwner(UUID owner) {
        cache.invalidate(Objects.requireNonNull(owner, "owner"));
    }

    private Map<String, PlayerWarp> snapshot(PlayerRef owner) {
        return cache.get(owner.uuid());
    }

    private Map<String, PlayerWarp> loadFresh(UUID ownerUuid) {
        Map<String, PlayerWarp> byName = new LinkedHashMap<>();
        for (PlayerWarp warp : delegate.ownedBy(new PlayerRef(ownerUuid, ownerUuid.toString()))) {
            byName.put(warp.name().value(), warp);
        }
        return byName;
    }
}
