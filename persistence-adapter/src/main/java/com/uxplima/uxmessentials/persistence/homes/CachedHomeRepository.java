package com.uxplima.uxmessentials.persistence.homes;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.uxplima.uxmessentials.homes.application.port.HomeRepository;
import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomeSet;
import com.uxplima.uxmessentials.homes.domain.HomeSlot;
import com.uxplima.uxmessentials.persistence.runtime.ReadThroughCache;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class CachedHomeRepository implements HomeRepository {

    private static final long DEFAULT_MAX_OWNERS = 10_000L;
    private static final Duration DEFAULT_TTL = Duration.ofMinutes(10);

    private final HomeRepository delegate;
    private final ReadThroughCache<UUID, HomeSet> cache;

    public CachedHomeRepository(HomeRepository delegate) {
        this(delegate, DEFAULT_MAX_OWNERS, DEFAULT_TTL);
    }

    public CachedHomeRepository(HomeRepository delegate, long maximumOwners, Duration ttl) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(ttl, "ttl");
        this.cache = ReadThroughCache.create(this::loadFresh, maximumOwners, ttl);
    }

    @Override
    public HomeSet load(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        return cache.get(owner.uuid());
    }

    @Override
    public int count(PlayerRef owner) {
        return load(owner).count();
    }

    @Override
    public Optional<Home> findSlot(PlayerRef owner, HomeSlot slot) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(slot, "slot");
        return cache.getIfPresent(owner.uuid())
                .map(set -> set.find(slot))
                .orElseGet(() -> delegate.findSlot(owner, slot));
    }

    @Override
    public void save(Home home) {
        Objects.requireNonNull(home, "home");
        delegate.save(home);
        cache.invalidate(home.owner().uuid());
    }

    @Override
    public void deleteSlot(PlayerRef owner, HomeSlot slot) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(slot, "slot");
        delegate.deleteSlot(owner, slot);
        cache.invalidate(owner.uuid());
    }

    @Override
    public void deleteAll(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        delegate.deleteAll(owner);
        cache.invalidate(owner.uuid());
    }

    @Override
    public Optional<List<Home>> peek(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        return cache.getIfPresent(owner.uuid()).map(HomeSet::all);
    }

    public void invalidateAll() {
        cache.invalidateAll();
    }

    public void invalidateOwner(UUID owner) {
        cache.invalidate(Objects.requireNonNull(owner, "owner"));
    }

    private HomeSet loadFresh(UUID ownerUuid) {
        return delegate.load(new PlayerRef(ownerUuid, ownerUuid.toString()));
    }
}
