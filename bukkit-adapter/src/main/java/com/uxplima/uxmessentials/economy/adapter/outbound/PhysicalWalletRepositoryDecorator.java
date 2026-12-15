package com.uxplima.uxmessentials.economy.adapter.outbound;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.economy.application.port.BaltopRow;
import com.uxplima.uxmessentials.economy.application.port.PendingTransactionRepository;
import com.uxplima.uxmessentials.economy.application.port.WalletRepository;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.economy.domain.Wallet;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PhysicalWalletRepositoryDecorator implements WalletRepository {

    private static final Duration MARSHAL_TIMEOUT = Duration.ofSeconds(5);
    private static final long WARN_THROTTLE_MILLIS = Duration.ofMinutes(1).toMillis();

    private final WalletRepository delegate;
    private final PendingTransactionRepository pendingRepo;
    private final BukkitInventoryCalculations calculations;
    private final CurrencyRegistry registry;
    private final Scheduler scheduler;
    private final PlayerLookup players;
    private final Logger log;
    private final Duration marshalTimeout;
    private final AtomicLong lastTimeoutWarnAt = new AtomicLong(Long.MIN_VALUE);
    private final EntityHandoff.Outcomes handoffOutcomes = new EntityHandoff.Outcomes() {
        @Override
        public void timedOut() {
            warnTimeout();
        }

        @Override
        public void failed(Throwable failure) {
            log.error("physical wallet inventory work failed", failure);
        }
    };

    public PhysicalWalletRepositoryDecorator(
            WalletRepository delegate,
            PendingTransactionRepository pendingRepo,
            BukkitInventoryCalculations calculations,
            CurrencyRegistry registry,
            Scheduler scheduler,
            PlayerLookup players,
            Logger log) {
        this(delegate, pendingRepo, calculations, registry, scheduler, players, log, MARSHAL_TIMEOUT);
    }

    PhysicalWalletRepositoryDecorator(
            WalletRepository delegate,
            PendingTransactionRepository pendingRepo,
            BukkitInventoryCalculations calculations,
            CurrencyRegistry registry,
            Scheduler scheduler,
            PlayerLookup players,
            Logger log,
            Duration marshalTimeout) {
        this.marshalTimeout = Objects.requireNonNull(marshalTimeout, "marshalTimeout");
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.pendingRepo = Objects.requireNonNull(pendingRepo, "pendingRepo");
        this.calculations = Objects.requireNonNull(calculations, "calculations");
        this.registry = Objects.requireNonNull(registry, "registry");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.players = Objects.requireNonNull(players, "players");
        this.log = Objects.requireNonNull(log, "log");
    }

    @Override
    public Optional<Wallet> findByOwner(PlayerRef owner) {
        Optional<Wallet> dbWalletOpt = delegate.findByOwner(owner);
        boolean isOnline = players.isOnline(owner.uuid());
        if (dbWalletOpt.isEmpty() && !isOnline) {
            return Optional.empty();
        }

        Wallet dbWallet = dbWalletOpt.orElseGet(() -> Wallet.empty(owner));
        Map<Currency, Money> balances = new LinkedHashMap<>(dbWallet.balances());
        boolean hasPhysical = registry.all().stream().anyMatch(Currency::isPhysical);
        if (!hasPhysical) {
            return Optional.of(Wallet.of(owner, balances));
        }
        if (isOnline) {
            onEntityVoid(owner, player -> {
                for (Currency currency : registry.all()) {
                    if (currency.isPhysical()) {
                        balances.put(currency, Money.of(currency, calculations.getBalance(player, currency)));
                    }
                }
            });
        } else {
            for (Currency currency : registry.all()) {
                if (currency.isPhysical()) {
                    balances.put(currency, Money.zero(currency));
                }
            }
        }
        return Optional.of(Wallet.of(owner, balances));
    }

    @Override
    public Wallet ensureOwner(PlayerRef owner) {
        delegate.ensureOwner(owner);
        return findByOwner(owner).orElseGet(() -> Wallet.empty(owner));
    }

    @Override
    public void upsertBalance(PlayerRef owner, Money balance) {
        if (!balance.currency().isPhysical()) {
            delegate.upsertBalance(owner, balance);
            return;
        }
        if (!players.isOnline(owner.uuid())) {
            pendingRepo.queueCredit(owner, balance.currency().id().value(), balance.amount());
            return;
        }
        boolean applied = applyOnEntity(owner, player -> {
            BigDecimal current = calculations.getBalance(player, balance.currency());
            BigDecimal diff = balance.amount().subtract(current);
            if (diff.signum() > 0) {
                calculations.credit(player, Money.of(balance.currency(), diff));
            } else if (diff.signum() < 0) {
                calculations.debit(player, Money.of(balance.currency(), diff.negate()));
            }
        });
        if (!applied) {
            throw new IllegalStateException("physical balance of " + owner.uuid() + " in "
                    + balance.currency().id().value() + " was not set: the holder's thread did not take the change");
        }
    }

    @Override
    public Result<Unit, TransferError> debit(PlayerRef owner, Money amount) {
        if (!amount.currency().isPhysical()) {
            return delegate.debit(owner, amount);
        }
        if (!players.isOnline(owner.uuid())) {
            return Result.err(TransferError.PLAYER_OFFLINE);
        }
        return onEntity(owner, player -> calculations.debit(player, amount), Result.err(TransferError.PLAYER_OFFLINE));
    }

    @Override
    public Result<Unit, TransferError> credit(PlayerRef owner, Money amount) {
        if (!amount.currency().isPhysical()) {
            return delegate.credit(owner, amount);
        }
        if (!players.isOnline(owner.uuid())) {
            pendingRepo.queueCredit(owner, amount.currency().id().value(), amount.amount());
            return Result.ok();
        }
        return onEntity(owner, player -> calculations.credit(player, amount), Result.err(TransferError.PLAYER_OFFLINE));
    }

    @Override
    public Result<Unit, TransferError> transfer(PlayerRef from, PlayerRef to, Money amount) {
        if (!amount.currency().isPhysical()) {
            return delegate.transfer(from, to, amount);
        }
        if (!players.isOnline(from.uuid())) {
            return Result.err(TransferError.PLAYER_OFFLINE);
        }
        Result<Unit, TransferError> debitResult =
                onEntity(from, player -> calculations.debit(player, amount), Result.err(TransferError.PLAYER_OFFLINE));
        if (debitResult.isErr()) {
            return debitResult;
        }
        if (players.isOnline(to.uuid())) {
            Result<Unit, TransferError> creditResult = onEntity(
                    to, player -> calculations.credit(player, amount), Result.err(TransferError.PLAYER_OFFLINE));
            if (creditResult.isErr()) {
                restore(from, amount);
                return creditResult;
            }
        } else {
            pendingRepo.queueCredit(to, amount.currency().id().value(), amount.amount());
        }
        return Result.ok();
    }

    @Override
    public Result<Unit, TransferError> exchange(PlayerRef owner, Money debit, Money credit) {
        if (!debit.currency().isPhysical() && !credit.currency().isPhysical()) {
            return delegate.exchange(owner, debit, credit);
        }
        Result<Unit, TransferError> debited = debit(owner, debit);
        if (debited.isErr()) {
            return debited;
        }
        Result<Unit, TransferError> credited = credit(owner, credit);
        if (credited.isErr()) {
            restore(owner, debit);
            return credited;
        }
        return Result.ok();
    }

    private void restore(PlayerRef owner, Money amount) {
        if (!amount.currency().isPhysical()) {
            Result<Unit, TransferError> back = delegate.credit(owner, amount);
            if (back.isErr()) {
                pendingRepo.queueCredit(owner, amount.currency().id().value(), amount.amount());
                log.warn(
                        "event=physical_rollback_queued player={} amount={} currency={} reason={}",
                        owner.uuid(),
                        amount.amount(),
                        amount.currency().id().value(),
                        back.errorOrThrow());
            }
            return;
        }
        Result<Unit, TransferError> back = players.isOnline(owner.uuid())
                ? onEntity(
                        owner, player -> calculations.credit(player, amount), Result.err(TransferError.PLAYER_OFFLINE))
                : Result.err(TransferError.PLAYER_OFFLINE);
        if (back.isErr()) {
            pendingRepo.queueCredit(owner, amount.currency().id().value(), amount.amount());
        }
    }

    @Override
    public List<BaltopRow> top(Currency currency, int limit) {
        if (!currency.isPhysical()) {
            return delegate.top(currency, limit);
        }
        List<PlayerRef> online = onGlobal(this::onlinePlayerRefs, List.of());
        List<BaltopRow> rows = new ArrayList<>();
        for (Map.Entry<PlayerRef, CompletableFuture<Optional<BaltopRow>>> entry : readEach(currency, online)) {
            await(entry.getValue(), Optional.<BaltopRow>empty()).ifPresent(rows::add);
        }
        rows.sort((r1, r2) -> r2.balance().amount().compareTo(r1.balance().amount()));
        return rows.size() > limit ? new ArrayList<>(rows.subList(0, limit)) : rows;
    }

    private List<PlayerRef> onlinePlayerRefs() {
        List<PlayerRef> refs = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            refs.add(new PlayerRef(player.getUniqueId(), player.getName()));
        }
        return refs;
    }

    private List<Map.Entry<PlayerRef, CompletableFuture<Optional<BaltopRow>>>> readEach(
            Currency currency, List<PlayerRef> online) {
        List<Map.Entry<PlayerRef, CompletableFuture<Optional<BaltopRow>>>> futures = new ArrayList<>(online.size());
        for (PlayerRef ref : online) {
            futures.add(Map.entry(ref, onEntityAsync(ref, player -> baltopRow(currency, ref, player))));
        }
        return futures;
    }

    private Optional<BaltopRow> baltopRow(Currency currency, PlayerRef ref, Player player) {
        BigDecimal bal = calculations.getBalance(player, currency);
        return bal.signum() > 0 ? Optional.of(new BaltopRow(ref, Money.of(currency, bal))) : Optional.empty();
    }

    private CompletableFuture<Optional<BaltopRow>> onEntityAsync(
            PlayerRef owner, Function<Player, Optional<BaltopRow>> work) {
        CompletableFuture<Optional<BaltopRow>> future = new CompletableFuture<>();
        if (scheduler.ownsEntity(owner)) {
            Player player = Bukkit.getPlayer(owner.uuid());
            future.complete(player == null || !player.isOnline() ? Optional.empty() : work.apply(player));
            return future;
        }
        scheduler.onEntity(
                owner,
                () -> {
                    Player player = Bukkit.getPlayer(owner.uuid());
                    if (player == null || !player.isOnline()) {
                        future.complete(Optional.empty());
                        return;
                    }
                    try {
                        future.complete(work.apply(player));
                    } catch (RuntimeException failure) {
                        future.completeExceptionally(failure);
                    }
                },
                () -> future.complete(Optional.empty()));
        return future;
    }

    private <T> T onEntity(PlayerRef owner, Function<Player, T> work, T fallback) {
        if (scheduler.ownsEntity(owner)) {
            Player player = Bukkit.getPlayer(owner.uuid());
            return player == null || !player.isOnline() ? fallback : work.apply(player);
        }
        EntityHandoff<T> handoff = new EntityHandoff<>();
        scheduler.onEntity(
                owner,
                () -> handoff.run(() -> {
                    Player player = Bukkit.getPlayer(owner.uuid());
                    return player == null || !player.isOnline() ? fallback : work.apply(player);
                }),
                () -> handoff.retire(fallback));
        return handoff.await(marshalTimeout, fallback, handoffOutcomes);
    }

    private void onEntityVoid(PlayerRef owner, Consumer<Player> work) {
        applyOnEntity(owner, work);
    }

    private boolean applyOnEntity(PlayerRef owner, Consumer<Player> work) {
        if (scheduler.ownsEntity(owner)) {
            Player player = Bukkit.getPlayer(owner.uuid());
            if (player == null || !player.isOnline()) {
                return false;
            }
            work.accept(player);
            return true;
        }
        EntityHandoff<Boolean> handoff = new EntityHandoff<>();
        scheduler.onEntity(
                owner,
                () -> handoff.run(() -> {
                    Player player = Bukkit.getPlayer(owner.uuid());
                    if (player == null || !player.isOnline()) {
                        return Boolean.FALSE;
                    }
                    work.accept(player);
                    return Boolean.TRUE;
                }),
                () -> handoff.retire(Boolean.FALSE));
        return handoff.await(marshalTimeout, Boolean.FALSE, handoffOutcomes);
    }

    private <T> T onGlobal(Supplier<T> work, T fallback) {
        if (scheduler.onGlobalThread()) {
            return work.get();
        }
        CompletableFuture<T> future = new CompletableFuture<>();
        scheduler.onGlobal(() -> {
            try {
                future.complete(work.get());
            } catch (RuntimeException failure) {
                future.completeExceptionally(failure);
            }
        });
        return await(future, fallback);
    }

    private <T> T await(CompletableFuture<T> future, T fallback) {
        try {
            return future.get(marshalTimeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return fallback;
        } catch (TimeoutException timeout) {
            warnTimeout();
            return fallback;
        } catch (java.util.concurrent.ExecutionException failure) {
            log.error("physical wallet inventory work failed", failure);
            return fallback;
        }
    }

    private void warnTimeout() {
        long now = System.currentTimeMillis();
        long previous = lastTimeoutWarnAt.get();
        if (now - previous >= WARN_THROTTLE_MILLIS && lastTimeoutWarnAt.compareAndSet(previous, now)) {
            log.warn("physical wallet inventory marshalling timed out after {}ms", marshalTimeout.toMillis());
        }
    }
}
