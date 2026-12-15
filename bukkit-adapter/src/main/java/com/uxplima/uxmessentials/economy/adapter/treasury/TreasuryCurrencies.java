package com.uxplima.uxmessentials.economy.adapter.treasury;

import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyId;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class TreasuryCurrencies {

    private final me.lokka30.treasury.api.economy.EconomyProvider treasury;
    private final CurrencyRegistry registry;

    TreasuryCurrencies(me.lokka30.treasury.api.economy.EconomyProvider treasury, CurrencyRegistry registry) {
        this.treasury = Objects.requireNonNull(treasury, "treasury");
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    Optional<me.lokka30.treasury.api.economy.currency.Currency> toTreasury(Currency currency) {
        Objects.requireNonNull(currency, "currency");
        return treasury.findCurrency(currency.id().value());
    }

    Set<Currency> served() {
        Set<Currency> served = new LinkedHashSet<>();
        for (CurrencyId id : registry.ids()) {
            registry.find(id).ifPresent(currency -> {
                if (toTreasury(currency).isPresent()) {
                    served.add(currency);
                }
            });
        }
        return served.isEmpty() ? Set.of(registry.defaultCurrency()) : served;
    }
}
