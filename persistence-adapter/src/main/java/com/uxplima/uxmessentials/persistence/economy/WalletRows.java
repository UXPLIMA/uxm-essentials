package com.uxplima.uxmessentials.persistence.economy;

import static com.uxplima.uxmessentials.persistence.jooq.tables.WalletBalances.WALLET_BALANCES;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyId;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.Wallet;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jooq.Record;

final class WalletRows {

    private WalletRows() {}

    static Wallet toWallet(PlayerRef owner, List<? extends Record> rows, CurrencyRegistry currencies) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(rows, "rows");
        Objects.requireNonNull(currencies, "currencies");
        Map<Currency, Money> balances = new LinkedHashMap<>();
        for (Record row : rows) {
            currencies
                    .find(CurrencyId.of(row.get(WALLET_BALANCES.CURRENCY)))
                    .ifPresent(currency -> balances.put(currency, Money.of(currency, row.get(WALLET_BALANCES.AMOUNT))));
        }
        return Wallet.of(owner, balances);
    }

    static String ownerKey(PlayerRef owner) {
        return owner.uuid().toString();
    }

    static String currencyKey(Money money) {
        return money.currency().id().value();
    }

    static BigDecimal amount(Money money) {
        return money.amount();
    }
}
