package com.uxplima.uxmessentials.economy.domain;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.event.EconomyEvent;
import com.uxplima.uxmessentials.economy.domain.event.WalletCredited;
import com.uxplima.uxmessentials.economy.domain.event.WalletDebited;
import com.uxplima.uxmessentials.economy.domain.event.WalletRejected;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;

public final class Wallet {

    private final PlayerRef owner;
    private final Map<Currency, Money> balances;

    private Wallet(PlayerRef owner, Map<Currency, Money> balances) {
        this.owner = owner;
        this.balances = balances;
    }

    public static Wallet empty(PlayerRef owner) {
        return new Wallet(Objects.requireNonNull(owner, "owner"), new LinkedHashMap<>());
    }

    public static Wallet of(PlayerRef owner, Map<Currency, Money> balances) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(balances, "balances");
        Map<Currency, Money> copy = new LinkedHashMap<>();
        for (Map.Entry<Currency, Money> entry : balances.entrySet()) {
            requireMatching(entry.getKey(), entry.getValue());
            copy.put(entry.getKey(), entry.getValue());
        }
        return new Wallet(owner, copy);
    }

    public PlayerRef owner() {
        return owner;
    }

    public Money balanceOf(Currency currency) {
        Objects.requireNonNull(currency, "currency");
        return balances.getOrDefault(currency, Money.zero(currency));
    }

    public Map<Currency, Money> balances() {
        return Map.copyOf(balances);
    }

    public Result<Change, Rejection> credit(Money amount, Instant now) {
        Money have = requireAmount(amount, now);
        Money resulting = have.plus(amount);
        if (resulting.amount().compareTo(amount.currency().max()) > 0) {
            return Result.err(rejected(amount, have, EconomyError.BALANCE_MAX_EXCEEDED, now));
        }
        Transaction tx = Transaction.credit(owner, amount, resulting, now);
        return Result.ok(applied(amount.currency(), resulting, new WalletCredited(owner, amount, resulting, tx, now)));
    }

    public Result<Change, Rejection> debit(Money amount, Instant now) {
        Money have = requireAmount(amount, now);
        Money resulting = have.minus(amount);
        if (resulting.amount().compareTo(amount.currency().min()) < 0) {
            return Result.err(rejected(amount, have, EconomyError.INSUFFICIENT_FUNDS, now));
        }
        Transaction tx = Transaction.debit(owner, amount, resulting, now);
        return Result.ok(applied(amount.currency(), resulting, new WalletDebited(owner, amount, resulting, tx, now)));
    }

    private Money requireAmount(Money amount, Instant now) {
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(now, "now");
        if (amount.isNegative()) {
            throw new IllegalArgumentException("wallet change amount must not be negative: " + amount.amount());
        }
        return balanceOf(amount.currency());
    }

    private Change applied(Currency currency, Money resulting, EconomyEvent event) {
        Map<Currency, Money> next = new LinkedHashMap<>(balances);
        next.put(currency, resulting);
        return Change.applied(new Wallet(owner, next), event);
    }

    private Rejection rejected(Money amount, Money have, EconomyError error, Instant now) {
        return new Rejection(error, new WalletRejected(owner, amount, have, error, now));
    }

    private static void requireMatching(Currency currency, Money money) {
        if (!currency.equals(money.currency())) {
            throw new IllegalArgumentException(
                    "balance currency mismatch: keyed " + currency + " holds " + money.currency());
        }
    }

    public record Change(Wallet result, EconomyEvent event) {

        public Change {
            Objects.requireNonNull(result, "result");
            Objects.requireNonNull(event, "event");
        }

        static Change applied(Wallet result, EconomyEvent event) {
            return new Change(result, event);
        }
    }
}
