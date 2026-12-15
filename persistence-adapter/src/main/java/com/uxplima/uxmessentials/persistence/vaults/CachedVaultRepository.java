package com.uxplima.uxmessentials.persistence.vaults;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.application.VaultSummary;
import com.uxplima.uxmessentials.vaults.application.port.VaultRepository;
import com.uxplima.uxmessentials.vaults.domain.Vault;
import com.uxplima.uxmessentials.vaults.domain.VaultId;
import com.uxplima.uxmessentials.vaults.domain.VaultPayment;
import com.uxplima.uxmessentials.vaults.domain.VaultStamp;
import org.jspecify.annotations.Nullable;

public final class CachedVaultRepository implements VaultRepository {

    private static final long DEFAULT_MAX_VAULTS = 10_000L;
    private static final Duration DEFAULT_TTL = Duration.ofMinutes(10);

    private final VaultRepository delegate;
    private final Cache<VaultId, Optional<Vault>> cache;

    public CachedVaultRepository(VaultRepository delegate) {
        this(delegate, DEFAULT_MAX_VAULTS, DEFAULT_TTL);
    }

    public CachedVaultRepository(VaultRepository delegate, long maximumVaults, Duration ttl) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(ttl, "ttl");
        this.cache = Caffeine.newBuilder()
                .maximumSize(maximumVaults)
                .expireAfterWrite(ttl)
                .build();
    }

    @Override
    public Optional<Vault> find(VaultId id) {
        Objects.requireNonNull(id, "id");
        return cache.get(id, delegate::find);
    }

    @Override
    public List<Integer> ownedIndices(PlayerRef owner) {
        return delegate.ownedIndices(owner);
    }

    @Override
    public List<VaultSummary> summaries(PlayerRef owner) {
        return delegate.summaries(owner);
    }

    @Override
    public int count(PlayerRef owner) {
        return delegate.count(owner);
    }

    @Override
    public VaultStamp save(Vault vault, String writer) {
        Objects.requireNonNull(vault, "vault");
        try {
            return delegate.save(vault, writer);
        } finally {
            cache.invalidate(vault.id());
        }
    }

    @Override
    public Optional<VaultStamp> writeContents(Vault vault, String writer, @Nullable VaultStamp onlyAt) {
        Objects.requireNonNull(vault, "vault");
        Optional<VaultStamp> written;
        try {
            written = delegate.writeContents(vault, writer, onlyAt);
        } catch (RuntimeException failure) {
            cache.invalidate(vault.id());
            throw failure;
        }
        if (written.isPresent()) {
            VaultStamp stamp = written.get();
            cache.asMap()
                    .computeIfPresent(
                            vault.id(), (id, cached) -> cached.map(stale -> stale.withContentsOf(vault, stamp)));
        } else {
            cache.invalidate(vault.id());
        }
        return written;
    }

    @Override
    public Optional<LastWrite> lastWrite(VaultId id) {
        return delegate.lastWrite(id);
    }

    @Override
    public boolean update(Vault vault, Columns columns) {
        Objects.requireNonNull(vault, "vault");
        Objects.requireNonNull(columns, "columns");
        boolean updated = delegate.update(vault, columns);
        cache.invalidate(vault.id());
        return updated;
    }

    @Override
    public boolean create(Vault vault) {
        Objects.requireNonNull(vault, "vault");
        boolean created = delegate.create(vault);
        cache.invalidate(vault.id());
        return created;
    }

    @Override
    public boolean delete(VaultId id, Optional<VaultPayment> expected) {
        Objects.requireNonNull(id, "id");
        boolean removed = delegate.delete(id, expected);
        cache.invalidate(id);
        return removed;
    }

    @Override
    public int deleteUntouchedBefore(Instant cutoff) {
        Objects.requireNonNull(cutoff, "cutoff");
        int purged = delegate.deleteUntouchedBefore(cutoff);
        cache.invalidateAll();
        return purged;
    }

    public void invalidateAll() {
        cache.invalidateAll();
    }

    public void invalidate(VaultId id) {
        cache.invalidate(Objects.requireNonNull(id, "id"));
    }
}
