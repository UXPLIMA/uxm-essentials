package com.uxplima.uxmessentials.persistence.economy;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import com.uxplima.uxmessentials.economy.application.port.BaltopRow;
import com.uxplima.uxmessentials.economy.application.port.WalletRepository;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.economy.domain.Wallet;
import com.uxplima.uxmessentials.persistence.runtime.ReadThroughCache;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CachedWalletRepository implements WalletRepository {

    private static final long DEFAULT_MAX_OWNERS = 10_000L;
    private static final Duration DEFAULT_TTL = Duration.ofMinutes(5);

    private final WalletRepository delegate;
    private final ReadThroughCache<UUID, Loaded> cache;
    private final AtomicLong generation = new AtomicLong();

    public CachedWalletRepository(WalletRepository delegate) {
        this(delegate, DEFAULT_MAX_OWNERS, DEFAULT_TTL);
    }

    public CachedWalletRepository(WalletRepository delegate, long maximumOwners, Duration ttl) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        Objects.requireNonNull(ttl, "ttl");
        this.cache = ReadThroughCache.create(this::loadFresh, maximumOwners, ttl);
    }

    @Override
    public Optional<Wallet> findByOwner(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        Loaded loaded = cache.get(owner.uuid());
        if (loaded.generation() != generation.get()) {
            cache.invalidate(owner.uuid());
            loaded = cache.get(owner.uuid());
        }
        return loaded.wallet();
    }

    @Override
    public Wallet ensureOwner(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        Wallet wallet = delegate.ensureOwner(owner);
        cache.invalidate(owner.uuid());
        return wallet;
    }

    @Override
    public void upsertBalance(PlayerRef owner, Money balance) {
        delegate.upsertBalance(owner, balance);
        cache.invalidate(Objects.requireNonNull(owner, "owner").uuid());
    }

    @Override
    public Result<Unit, TransferError> transfer(PlayerRef from, PlayerRef to, Money amount) {
        Result<Unit, TransferError> result = delegate.transfer(from, to, amount);
        cache.invalidate(Objects.requireNonNull(from, "from").uuid());
        cache.invalidate(Objects.requireNonNull(to, "to").uuid());
        return result;
    }

    @Override
    public Result<Unit, TransferError> debit(PlayerRef owner, Money amount) {
        Result<Unit, TransferError> result = delegate.debit(owner, amount);
        cache.invalidate(Objects.requireNonNull(owner, "owner").uuid());
        return result;
    }

    @Override
    public Result<Unit, TransferError> credit(PlayerRef owner, Money amount) {
        Result<Unit, TransferError> result = delegate.credit(owner, amount);
        cache.invalidate(Objects.requireNonNull(owner, "owner").uuid());
        return result;
    }

    @Override
    public Result<Unit, TransferError> exchange(PlayerRef owner, Money debit, Money credit) {
        Result<Unit, TransferError> result = delegate.exchange(owner, debit, credit);
        cache.invalidate(Objects.requireNonNull(owner, "owner").uuid());
        return result;
    }

    @Override
    public List<BaltopRow> top(Currency currency, int limit) {
        return delegate.top(currency, limit);
    }

    public void invalidateAll() {
        generation.incrementAndGet();
        cache.invalidateAll();
    }

    public void invalidateOwner(UUID owner) {
        cache.invalidate(Objects.requireNonNull(owner, "owner"));
    }

    private Loaded loadFresh(UUID ownerUuid) {
        long startedIn = generation.get();
        return new Loaded(delegate.findByOwner(new PlayerRef(ownerUuid, ownerUuid.toString())), startedIn);
    }

    private record Loaded(Optional<Wallet> wallet, long generation) {}
}
