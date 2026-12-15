package com.uxplima.uxmessentials.persistence.economy;

import static com.uxplima.uxmessentials.persistence.jooq.tables.EconomyOwners.ECONOMY_OWNERS;
import static com.uxplima.uxmessentials.persistence.jooq.tables.WalletBalances.WALLET_BALANCES;

import java.math.BigDecimal;

import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.persistence.runtime.ColumnFit;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class WalletLegs {

    private WalletLegs() {}

    static int guardedDebit(DSLContext dsl, PlayerRef owner, Money amount) {
        return dsl.update(WALLET_BALANCES)
                .set(WALLET_BALANCES.AMOUNT, WALLET_BALANCES.AMOUNT.minus(amount.amount()))
                .where(WALLET_BALANCES.OWNER.eq(WalletRows.ownerKey(owner)))
                .and(WALLET_BALANCES.CURRENCY.eq(WalletRows.currencyKey(amount)))
                .and(WALLET_BALANCES.AMOUNT.ge(amount.amount()))
                .execute();
    }

    static boolean creditFitsClamp(DSLContext dsl, PlayerRef owner, Money amount) {
        BigDecimal current = dsl.select(WALLET_BALANCES.AMOUNT)
                .from(WALLET_BALANCES)
                .where(WALLET_BALANCES.OWNER.eq(WalletRows.ownerKey(owner)))
                .and(WALLET_BALANCES.CURRENCY.eq(WalletRows.currencyKey(amount)))
                .fetchOptional(WALLET_BALANCES.AMOUNT)
                .orElse(BigDecimal.ZERO);
        return current.add(amount.amount()).compareTo(amount.currency().max()) <= 0;
    }

    static void creditRow(DSLContext dsl, PlayerRef owner, Money amount, long createdAt) {
        upsertOwner(dsl, owner, createdAt);
        dsl.insertInto(WALLET_BALANCES)
                .set(WALLET_BALANCES.OWNER, WalletRows.ownerKey(owner))
                .set(WALLET_BALANCES.CURRENCY, WalletRows.currencyKey(amount))
                .set(WALLET_BALANCES.AMOUNT, WalletRows.amount(amount))
                .onConflict(WALLET_BALANCES.OWNER, WALLET_BALANCES.CURRENCY)
                .doUpdate()
                .set(WALLET_BALANCES.AMOUNT, WALLET_BALANCES.AMOUNT.plus(amount.amount()))
                .execute();
    }

    static void upsertOwner(DSLContext dsl, PlayerRef owner, long createdAt) {
        dsl.insertInto(ECONOMY_OWNERS)
                .set(ECONOMY_OWNERS.OWNER, WalletRows.ownerKey(owner))
                .set(ECONOMY_OWNERS.NAME, ownerName(owner))
                .set(ECONOMY_OWNERS.CREATED_AT, createdAt)
                .onConflict(ECONOMY_OWNERS.OWNER)
                .doNothing()
                .execute();
    }

    private static String ownerName(PlayerRef owner) {
        return ColumnFit.name(ECONOMY_OWNERS.NAME, owner.name());
    }
}
