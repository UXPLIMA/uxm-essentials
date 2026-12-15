package com.uxplima.uxmessentials.shared.adapter.outbound.bus;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.persistence.vaults.CachedVaultRepository;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.network.VaultChanged;
import com.uxplima.uxmessentials.vaults.application.VaultSummary;
import com.uxplima.uxmessentials.vaults.application.port.VaultRepository;
import com.uxplima.uxmessentials.vaults.domain.Vault;
import com.uxplima.uxmessentials.vaults.domain.VaultId;
import com.uxplima.uxmessentials.vaults.domain.VaultPayment;
import com.uxplima.uxmessentials.vaults.domain.VaultStamp;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class VaultSync {

    private VaultSync() {}

    public static VaultRepository repository(CachedVaultRepository delegate, BusPublisher bus) {
        Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(bus, "bus");
        return new Broadcasting(delegate, bus);
    }

    public static RemoteSyncListener listener(CachedVaultRepository cache) {
        return listener(cache, id -> {});
    }

    public static RemoteSyncListener listener(CachedVaultRepository cache, Consumer<VaultId> changed) {
        Objects.requireNonNull(cache, "cache");
        Objects.requireNonNull(changed, "changed");
        return message -> {
            if (message instanceof VaultChanged remote) {
                VaultId id = new VaultId(remote.owner(), remote.vaultIndex());
                cache.invalidate(id);
                changed.accept(id);
            }
        };
    }

    private static final class Broadcasting implements VaultRepository {

        private final VaultRepository delegate;
        private final BusPublisher bus;

        Broadcasting(VaultRepository delegate, BusPublisher bus) {
            this.delegate = delegate;
            this.bus = bus;
        }

        @Override
        public Optional<Vault> find(VaultId id) {
            return delegate.find(id);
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
            VaultStamp written = delegate.save(vault, writer);
            announce(vault.id());
            return written;
        }

        @Override
        public Optional<VaultStamp> writeContents(Vault vault, String writer, @Nullable VaultStamp onlyAt) {
            Optional<VaultStamp> written = delegate.writeContents(vault, writer, onlyAt);
            announce(vault.id());
            return written;
        }

        @Override
        public Optional<LastWrite> lastWrite(VaultId id) {
            return delegate.lastWrite(id);
        }

        @Override
        public boolean update(Vault vault, Columns columns) {
            boolean updated = delegate.update(vault, columns);
            announce(vault.id());
            return updated;
        }

        @Override
        public boolean create(Vault vault) {
            boolean created = delegate.create(vault);
            announce(vault.id());
            return created;
        }

        @Override
        public boolean delete(VaultId id, Optional<VaultPayment> expected) {
            boolean removed = delegate.delete(id, expected);
            announce(id);
            return removed;
        }

        @Override
        public int deleteUntouchedBefore(java.time.Instant cutoff) {
            return delegate.deleteUntouchedBefore(cutoff);
        }

        private void announce(VaultId id) {
            bus.publish(new VaultChanged(bus.serverId(), id.owner(), id.index()));
        }
    }
}
