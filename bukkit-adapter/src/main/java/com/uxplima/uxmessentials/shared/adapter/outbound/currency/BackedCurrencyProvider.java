package com.uxplima.uxmessentials.shared.adapter.outbound.currency;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.UUID;

import com.uxplima.uxmessentials.economy.application.port.CurrencyBackend;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class BackedCurrencyProvider implements CurrencyProvider {

    private final String spec;
    private final CurrencyBackend backend;
    private final Currency currency;

    public BackedCurrencyProvider(String spec, CurrencyBackend backend, Currency currency) {
        this.spec = Objects.requireNonNull(spec, "spec");
        this.backend = Objects.requireNonNull(backend, "backend");
        this.currency = Objects.requireNonNull(currency, "currency");
    }

    @Override
    public String id() {
        return spec;
    }

    @Override
    public boolean available() {
        return backend.available();
    }

    @Override
    public double balance(UUID player) {
        return available() ? backend.balance(ref(player), currency).amount().doubleValue() : 0;
    }

    @Override
    public boolean has(UUID player, double amount) {
        return available()
                && backend.balance(ref(player), currency).amount().compareTo(BigDecimal.valueOf(amount)) >= 0;
    }

    @Override
    public boolean withdraw(UUID player, double amount) {
        return backend.debit(ref(player), money(amount)).isOk();
    }

    @Override
    public boolean deposit(UUID player, double amount) {
        return backend.credit(ref(player), money(amount)).isOk();
    }

    @Override
    public String format(double amount) {
        return CurrencyAmounts.plain(amount);
    }

    private Money money(double amount) {
        return Money.of(currency, BigDecimal.valueOf(amount));
    }

    private static PlayerRef ref(UUID player) {
        return new PlayerRef(Objects.requireNonNull(player, "player"), "");
    }
}
