package com.uxplima.uxmessentials.economy.domain;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class ExchangeRegistry {

    private final Map<RateKey, ExchangeRate> rates;

    public ExchangeRegistry(Collection<ExchangeRate> exchangeRates) {
        Objects.requireNonNull(exchangeRates, "exchangeRates");
        this.rates = new HashMap<>();
        for (ExchangeRate rate : exchangeRates) {
            rates.put(new RateKey(rate.source(), rate.target()), rate);
        }
    }

    public Optional<ExchangeRate> findRate(CurrencyId source, CurrencyId target) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(target, "target");
        return Optional.ofNullable(rates.get(new RateKey(source, target)));
    }

    private record RateKey(CurrencyId source, CurrencyId target) {}
}
