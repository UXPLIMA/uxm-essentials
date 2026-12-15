package com.uxplima.uxmessentials.economy.adapter.outbound.backend;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import org.bukkit.Server;
import org.bukkit.entity.Player;

import com.uxplima.uxmessentials.economy.adapter.outbound.EntityHandoff;
import com.uxplima.uxmessentials.economy.application.port.BaltopRow;
import com.uxplima.uxmessentials.economy.application.port.CurrencyBackend;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.Precision;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.Scheduler;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class ExpCurrencyBackend implements CurrencyBackend {

    private static final Duration HOP_TIMEOUT = Duration.ofSeconds(2);

    private final Server server;
    private final Scheduler scheduler;
    private final AtomicBoolean warned = new AtomicBoolean();
    private final EntityHandoff.Outcomes outcomes;

    public ExpCurrencyBackend(Server server, Scheduler scheduler, Logger log) {
        this.server = Objects.requireNonNull(server, "server");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        Objects.requireNonNull(log, "log");
        this.outcomes = new EntityHandoff.Outcomes() {
            @Override
            public void timedOut() {
                if (warned.compareAndSet(false, true)) {
                    log.warn("event=currency_backend_failed id=exp reason=hop_timeout");
                }
            }

            @Override
            public void failed(Throwable failure) {
                log.error("event=currency_backend_failed id=exp", failure);
            }
        };
    }

    @Override
    public String id() {
        return "exp";
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public boolean worksOffline() {
        return false;
    }

    @Override
    public boolean atomicDebit() {
        return false;
    }

    @Override
    public Precision precision() {
        return Precision.INTEGRAL;
    }

    @Override
    public Money balance(PlayerRef owner, Currency currency) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(currency, "currency");
        Optional<Money> read = onOwnerThread(
                owner,
                () -> Optional.of(readBalance(owner, currency)),
                Optional.of(Money.zero(currency)),
                Optional.empty());
        return read.orElseThrow(() -> new IllegalStateException("exp balance of " + owner.uuid() + " did not answer"));
    }

    private Money readBalance(PlayerRef owner, Currency currency) {
        Player player = server.getPlayer(owner.uuid());
        return player == null ? Money.zero(currency) : Money.of(currency, BigDecimal.valueOf(readTotal(player)));
    }

    @Override
    public Result<Unit, TransferError> credit(PlayerRef owner, Money amount) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(amount, "amount");
        Result<Unit, TransferError> offline = Result.err(TransferError.PLAYER_OFFLINE);
        return onOwnerThread(owner, () -> applyCredit(owner, amount), offline, offline);
    }

    private Result<Unit, TransferError> applyCredit(PlayerRef owner, Money amount) {
        Player player = server.getPlayer(owner.uuid());
        if (player == null) {
            return Result.err(TransferError.PLAYER_OFFLINE);
        }
        applyTotal(player, readTotal(player) + whole(amount));
        return Result.ok();
    }

    @Override
    public Result<Unit, TransferError> debit(PlayerRef owner, Money amount) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(amount, "amount");
        Result<Unit, TransferError> offline = Result.err(TransferError.PLAYER_OFFLINE);
        return onOwnerThread(owner, () -> applyDebit(owner, amount), offline, offline);
    }

    private Result<Unit, TransferError> applyDebit(PlayerRef owner, Money amount) {
        Player player = server.getPlayer(owner.uuid());
        if (player == null) {
            return Result.err(TransferError.PLAYER_OFFLINE);
        }
        int total = readTotal(player);
        int wanted = whole(amount);
        if (total < wanted) {
            return Result.err(TransferError.INSUFFICIENT_FUNDS);
        }
        applyTotal(player, total - wanted);
        return Result.ok();
    }

    @Override
    public List<BaltopRow> top(Currency currency, int limit) {
        Objects.requireNonNull(currency, "currency");
        return List.of();
    }

    private <T> T onOwnerThread(PlayerRef owner, Supplier<T> work, T offline, T unknown) {
        if (scheduler.ownsEntity(owner)) {
            return work.get();
        }
        EntityHandoff<T> hop = new EntityHandoff<>();
        scheduler.onEntity(owner, () -> hop.run(work), () -> hop.retire(offline));
        return hop.await(HOP_TIMEOUT, unknown, outcomes);
    }

    private static int whole(Money amount) {
        return amount.amount().setScale(0, RoundingMode.HALF_UP).intValueExact();
    }

    private static int readTotal(Player player) {
        int level = player.getLevel();
        int total = 0;
        for (int l = 0; l < level; l++) {
            total += expToNext(l);
        }
        return total + Math.round(player.getExp() * expToNext(level));
    }

    private static void applyTotal(Player player, int total) {
        int remaining = Math.max(0, total);
        int level = 0;
        while (level < 1_000_000 && remaining >= expToNext(level)) {
            remaining -= expToNext(level);
            level++;
        }
        player.setLevel(level);
        player.setExp((float) remaining / expToNext(level));
    }

    private static int expToNext(int level) {
        if (level >= 31) {
            return 9 * level - 158;
        }
        if (level >= 16) {
            return 5 * level - 38;
        }
        return 2 * level + 7;
    }
}
