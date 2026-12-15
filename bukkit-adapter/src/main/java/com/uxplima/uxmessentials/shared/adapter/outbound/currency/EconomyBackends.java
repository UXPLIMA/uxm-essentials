package com.uxplima.uxmessentials.shared.adapter.outbound.currency;

import java.util.Objects;

import com.uxplima.uxmessentials.economy.application.port.CurrencyBackendRegistry;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;

public record EconomyBackends(CurrencyBackendRegistry backends, CurrencyRegistry currencies) {

    public EconomyBackends {
        Objects.requireNonNull(backends, "backends");
        Objects.requireNonNull(currencies, "currencies");
    }
}
