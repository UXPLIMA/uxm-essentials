package com.uxplima.uxmessentials.economy.application;

import java.util.Objects;
import java.util.Set;

import com.uxplima.uxmessentials.economy.application.port.CurrencyBackend;
import com.uxplima.uxmessentials.economy.application.port.CurrencyBackendRegistry;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyId;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;

public final class RecurringChargePolicy {

    private RecurringChargePolicy() {}

    public static void validate(
            CurrencyRegistry currencies,
            CurrencyBackendRegistry backends,
            Set<CurrencyId> recurring,
            boolean allowNonAtomic) {
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(backends, "backends");
        Objects.requireNonNull(recurring, "recurring");
        if (allowNonAtomic) {
            return;
        }
        for (CurrencyId id : recurring) {
            Currency currency = currencies
                    .find(id)
                    .orElseThrow(
                            () -> new IllegalStateException("recurring charge names unknown currency " + id.value()));
            CurrencyBackend backend = backends.find(currency.backendId())
                    .orElseThrow(() -> new IllegalStateException(
                            "currency " + id.value() + " names unknown backend " + currency.backendId()));
            if (!backend.atomicDebit()) {
                throw new IllegalStateException("currency " + id.value() + " is held by backend '" + backend.id()
                        + "', whose debit is not guarded, so it may not carry a recurring charge. Move the charge to"
                        + " a native currency, or set economy.allow-nonatomic-recurring = true to accept the"
                        + " double-charge risk.");
            }
        }
    }
}
