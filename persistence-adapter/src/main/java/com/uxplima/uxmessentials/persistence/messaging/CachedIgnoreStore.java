package com.uxplima.uxmessentials.persistence.messaging;

import java.time.Duration;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.messaging.application.port.IgnoreStore;
import com.uxplima.uxmessentials.messaging.domain.IgnoreList;
import com.uxplima.uxmessentials.messaging.domain.IgnoreScope;
import com.uxplima.uxmessentials.persistence.runtime.ReadThroughCache;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class CachedIgnoreStore implements IgnoreStore {

    private static final long DEFAULT_MAX_OWNERS = 10_000L;
    private static final Duration DEFAULT_TTL = Duration.ofMinutes(10);

    private final IgnoreStore delegate;
    private final ReadThroughCache<UUID, IgnoreList> cache;

    public CachedIgnoreStore(IgnoreStore delegate) {
        this(delegate, DEFAULT_MAX_OWNERS, DEFAULT_TTL);
    }

    public CachedIgnoreStore(IgnoreStore delegate, long maximumOwners, Duration ttl) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(ttl, "ttl");
        this.cache = ReadThroughCache.create(this::loadFresh, maximumOwners, ttl);
    }

    @Override
    public IgnoreList load(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        return cache.get(owner.uuid());
    }

    @Override
    public void ignore(PlayerRef owner, PlayerRef ignored, IgnoreScope scope) {
        delegate.ignore(owner, ignored, scope);
        cache.invalidate(Objects.requireNonNull(owner, "owner").uuid());
    }

    @Override
    public void unignore(PlayerRef owner, PlayerRef ignored) {
        delegate.unignore(owner, ignored);
        cache.invalidate(Objects.requireNonNull(owner, "owner").uuid());
    }

    public void invalidateAll() {
        cache.invalidateAll();
    }

    public void invalidateOwner(UUID owner) {
        cache.invalidate(Objects.requireNonNull(owner, "owner"));
    }

    private IgnoreList loadFresh(UUID ownerUuid) {
        return delegate.load(new PlayerRef(ownerUuid, ownerUuid.toString()));
    }
}
