package com.uxplima.uxmessentials.economy.application;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.application.port.EconomyAudit;
import com.uxplima.uxmessentials.economy.application.port.WorthOverrideStore;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class SetWorth {

    private final WorthOverrideStore store;
    private final EconomyNotifier notifier;
    private final EconomyAudit audit;
    private final Currency defaultCurrency;
    private final Collection<Currency> currencies;

    public SetWorth(
            WorthOverrideStore store,
            EconomyNotifier notifier,
            EconomyAudit audit,
            Currency defaultCurrency,
            Collection<Currency> currencies) {
        this.store = Objects.requireNonNull(store, "store");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.audit = Objects.requireNonNull(audit, "audit");
        this.defaultCurrency = Objects.requireNonNull(defaultCurrency, "defaultCurrency");
        this.currencies = java.util.List.copyOf(currencies);
    }

    public void set(PlayerRef actor, String material, BigDecimal price) {
        set(actor, material, price, defaultCurrency.id().value());
    }

    public void set(PlayerRef actor, String material, BigDecimal price, String currencyId) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(price, "price");
        Objects.requireNonNull(currencyId, "currencyId");
        if (price.signum() <= 0) {
            clear(actor, material);
            return;
        }
        Currency currency = resolve(currencyId);
        store.set(material, price, currency.id().value());
        Money worth = Money.of(currency, price);
        audit.worthSet(actor, material, worth);
        notifier.send(
                actor, EconomyMessageKey.SETWORTH_SET, Map.of("item", material, "amount", notifier.amount(worth)));
    }

    private Currency resolve(String currencyId) {
        return currencies.stream()
                .filter(c -> c.id().value().equalsIgnoreCase(currencyId))
                .findFirst()
                .orElse(defaultCurrency);
    }

    public void clear(PlayerRef actor, String material) {
        Objects.requireNonNull(actor, "actor");
        Objects.requireNonNull(material, "material");
        if (!store.remove(material)) {
            notifier.send(actor, EconomyMessageKey.SETWORTH_NOT_SET, Map.of("item", material));
            return;
        }
        audit.worthCleared(actor, material);
        notifier.send(actor, EconomyMessageKey.SETWORTH_CLEARED, Map.of("item", material));
    }
}
