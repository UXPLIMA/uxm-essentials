package com.uxplima.uxmessentials.economy.domain;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class CurrencyRegistry {

    private final Map<CurrencyId, Currency> byId;
    private final Currency defaultCurrency;

    private CurrencyRegistry(Map<CurrencyId, Currency> byId, Currency defaultCurrency) {
        this.byId = byId;
        this.defaultCurrency = defaultCurrency;
    }

    public static CurrencyRegistry of(Collection<Currency> currencies, CurrencyId defaultId) {
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(defaultId, "defaultId");
        if (currencies.isEmpty()) {
            throw new IllegalArgumentException("at least one currency must be configured");
        }
        Map<CurrencyId, Currency> byId = new LinkedHashMap<>();
        for (Currency currency : currencies) {
            byId.put(currency.id(), currency);
        }
        Currency resolved = byId.get(defaultId);
        if (resolved == null) {
            throw new IllegalArgumentException("default currency is not among the configured currencies: " + defaultId);
        }
        return new CurrencyRegistry(byId, resolved);
    }

    public static CurrencyRegistry single(Currency only) {
        Objects.requireNonNull(only, "only");
        return of(Set.of(only), only.id());
    }

    public Currency defaultCurrency() {
        return defaultCurrency;
    }

    public Optional<Currency> find(CurrencyId id) {
        return Optional.ofNullable(byId.get(Objects.requireNonNull(id, "id")));
    }

    public Set<Currency> all() {
        return Set.copyOf(byId.values());
    }

    public Set<CurrencyId> ids() {
        return Set.copyOf(byId.keySet());
    }
}
