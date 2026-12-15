package com.uxplima.uxmessentials.persistence.economy;

import static com.uxplima.uxmessentials.persistence.jooq.tables.EconomyOwners.ECONOMY_OWNERS;
import static com.uxplima.uxmessentials.persistence.jooq.tables.WalletBalances.WALLET_BALANCES;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.application.port.BaltopRow;
import com.uxplima.uxmessentials.economy.application.port.WalletRepository;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.economy.domain.Wallet;
import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class JooqWalletRepository extends JooqRepository implements WalletRepository {

    private final CurrencyRegistry currencies;
    private final Clock clock;

    public JooqWalletRepository(DSLContext dsl, CurrencyRegistry currencies, Clock clock) {
        super(dsl);
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public Optional<Wallet> findByOwner(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        String key = WalletRows.ownerKey(owner);
        return read(dsl -> {
            boolean known = dsl.fetchExists(ECONOMY_OWNERS, ECONOMY_OWNERS.OWNER.eq(key))
                    || dsl.fetchExists(WALLET_BALANCES, WALLET_BALANCES.OWNER.eq(key));
            if (!known) {
                return Optional.empty();
            }
            return Optional.of(WalletRows.toWallet(
                    owner,
                    dsl.selectFrom(WALLET_BALANCES)
                            .where(WALLET_BALANCES.OWNER.eq(key))
                            .fetch(),
                    currencies));
        });
    }

    @Override
    public Wallet ensureOwner(PlayerRef owner) {
        Objects.requireNonNull(owner, "owner");
        return writeRetrying(dsl -> {
            upsertOwner(dsl, owner);
            return WalletRows.toWallet(
                    owner,
                    dsl.selectFrom(WALLET_BALANCES)
                            .where(WALLET_BALANCES.OWNER.eq(WalletRows.ownerKey(owner)))
                            .fetch(),
                    currencies);
        });
    }

    @Override
    public void upsertBalance(PlayerRef owner, Money balance) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(balance, "balance");
        writeRetrying(dsl -> {
            upsertOwner(dsl, owner);
            dsl.insertInto(WALLET_BALANCES)
                    .set(WALLET_BALANCES.OWNER, WalletRows.ownerKey(owner))
                    .set(WALLET_BALANCES.CURRENCY, WalletRows.currencyKey(balance))
                    .set(WALLET_BALANCES.AMOUNT, WalletRows.amount(balance))
                    .onConflict(WALLET_BALANCES.OWNER, WALLET_BALANCES.CURRENCY)
                    .doUpdate()
                    .set(WALLET_BALANCES.AMOUNT, WalletRows.amount(balance))
                    .execute();
            return null;
        });
    }

    @Override
    public Result<Unit, TransferError> transfer(PlayerRef from, PlayerRef to, Money amount) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(amount, "amount");
        try {
            return writeRetrying(dsl -> {
                if (guardedDebit(dsl, from, amount) == 0) {
                    return Result.err(TransferError.INSUFFICIENT_FUNDS);
                }
                BigDecimal max = amount.currency().max();
                BigDecimal current = balanceWithin(dsl, to, amount.currency());
                if (current.add(amount.amount()).compareTo(max) > 0) {
                    throw new RollbackSignal(TransferError.BALANCE_MAX_EXCEEDED);
                }
                upsertOwner(dsl, to);
                creditRow(dsl, to, amount);
                return Result.ok();
            });
        } catch (RollbackSignal rolledBack) {
            return Result.err(rolledBack.error);
        }
    }

    @Override
    public Result<Unit, TransferError> debit(PlayerRef owner, Money amount) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(amount, "amount");
        return writeRetrying(dsl ->
                guardedDebit(dsl, owner, amount) == 0 ? Result.err(TransferError.INSUFFICIENT_FUNDS) : Result.ok());
    }

    @Override
    public Result<Unit, TransferError> credit(PlayerRef owner, Money amount) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(amount, "amount");
        return writeRetrying(dsl -> {
            BigDecimal max = amount.currency().max();
            BigDecimal current = balanceWithin(dsl, owner, amount.currency());
            if (current.add(amount.amount()).compareTo(max) > 0) {
                return Result.err(TransferError.BALANCE_MAX_EXCEEDED);
            }
            upsertOwner(dsl, owner);
            creditRow(dsl, owner, amount);
            return Result.ok();
        });
    }

    @Override
    public Result<Unit, TransferError> exchange(PlayerRef owner, Money debit, Money credit) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(debit, "debit");
        Objects.requireNonNull(credit, "credit");
        try {
            return writeRetrying(dsl -> {
                if (guardedDebit(dsl, owner, debit) == 0) {
                    return Result.err(TransferError.INSUFFICIENT_FUNDS);
                }
                BigDecimal max = credit.currency().max();
                BigDecimal current = balanceWithin(dsl, owner, credit.currency());
                if (current.add(credit.amount()).compareTo(max) > 0) {
                    throw new RollbackSignal(TransferError.BALANCE_MAX_EXCEEDED);
                }
                creditRow(dsl, owner, credit);
                return Result.ok();
            });
        } catch (RollbackSignal rolledBack) {
            return Result.err(rolledBack.error);
        }
    }

    private static final class RollbackSignal extends RuntimeException {
        private final transient TransferError error;

        RollbackSignal(TransferError error) {
            super(null, null, false, false);
            this.error = error;
        }
    }

    @Override
    public List<BaltopRow> top(Currency currency, int limit) {
        Objects.requireNonNull(currency, "currency");
        if (limit <= 0) {
            throw new IllegalArgumentException("baltop limit must be positive: " + limit);
        }
        return read(dsl -> dsl.select(WALLET_BALANCES.OWNER, WALLET_BALANCES.AMOUNT, ECONOMY_OWNERS.NAME)
                .from(WALLET_BALANCES)
                .leftJoin(ECONOMY_OWNERS)
                .on(WALLET_BALANCES.OWNER.eq(ECONOMY_OWNERS.OWNER))
                .where(WALLET_BALANCES.CURRENCY.eq(currency.id().value()))
                .orderBy(WALLET_BALANCES.AMOUNT.desc())
                .limit(limit)
                .fetch()
                .map(row -> new BaltopRow(
                        ownerRef(row.get(WALLET_BALANCES.OWNER), row.get(ECONOMY_OWNERS.NAME)),
                        Money.of(currency, row.get(WALLET_BALANCES.AMOUNT)))));
    }

    private int guardedDebit(DSLContext dsl, PlayerRef owner, Money amount) {
        return dsl.update(WALLET_BALANCES)
                .set(WALLET_BALANCES.AMOUNT, WALLET_BALANCES.AMOUNT.minus(amount.amount()))
                .where(WALLET_BALANCES.OWNER.eq(WalletRows.ownerKey(owner)))
                .and(WALLET_BALANCES.CURRENCY.eq(WalletRows.currencyKey(amount)))
                .and(WALLET_BALANCES.AMOUNT.ge(amount.amount()))
                .execute();
    }

    private void creditRow(DSLContext dsl, PlayerRef owner, Money amount) {
        dsl.insertInto(WALLET_BALANCES)
                .set(WALLET_BALANCES.OWNER, WalletRows.ownerKey(owner))
                .set(WALLET_BALANCES.CURRENCY, WalletRows.currencyKey(amount))
                .set(WALLET_BALANCES.AMOUNT, WalletRows.amount(amount))
                .onConflict(WALLET_BALANCES.OWNER, WALLET_BALANCES.CURRENCY)
                .doUpdate()
                .set(WALLET_BALANCES.AMOUNT, WALLET_BALANCES.AMOUNT.plus(amount.amount()))
                .execute();
    }

    private BigDecimal balanceWithin(DSLContext dsl, PlayerRef owner, Currency currency) {
        return dsl.select(WALLET_BALANCES.AMOUNT)
                .from(WALLET_BALANCES)
                .where(WALLET_BALANCES.OWNER.eq(WalletRows.ownerKey(owner)))
                .and(WALLET_BALANCES.CURRENCY.eq(currency.id().value()))
                .fetchOptional(WALLET_BALANCES.AMOUNT)
                .orElse(BigDecimal.ZERO);
    }

    private void upsertOwner(DSLContext dsl, PlayerRef owner) {
        WalletLegs.upsertOwner(dsl, owner, clock.instant().toEpochMilli());
    }

    private static PlayerRef ownerRef(String uuid, @org.jspecify.annotations.Nullable String name) {
        String resolved = name == null || name.isBlank() ? uuid : name;
        return new PlayerRef(java.util.UUID.fromString(uuid), resolved);
    }
}
