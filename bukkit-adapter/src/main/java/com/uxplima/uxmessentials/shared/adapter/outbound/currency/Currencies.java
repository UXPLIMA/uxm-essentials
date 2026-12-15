package com.uxplima.uxmessentials.shared.adapter.outbound.currency;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import com.uxplima.uxmessentials.economy.application.port.CurrencyBackend;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyId;
import com.uxplima.uxmessentials.economy.domain.Precision;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.Nullable;

public final class Currencies {

    private static final BigDecimal UNBOUNDED_MAX = new BigDecimal("1000000000000000000000");

    private final Supplier<@Nullable EconomyBackends> backends;
    private final Logger log;
    private final String defaultSpec;
    private final ConcurrentMap<String, CurrencyProvider> cache = new ConcurrentHashMap<>();
    private final AtomicBoolean warnedUnwired = new AtomicBoolean();

    public Currencies(Supplier<@Nullable EconomyBackends> backends, Logger log, String defaultCurrency) {
        this.backends = Objects.requireNonNull(backends, "backends");
        this.log = Objects.requireNonNull(log, "log");
        Objects.requireNonNull(defaultCurrency, "defaultCurrency");
        String configured = normalise(defaultCurrency);
        this.defaultSpec = configured.isEmpty() ? "vault" : configured;
    }

    public CurrencyProvider resolve(String spec) {
        Objects.requireNonNull(spec, "spec");
        String normalised = normalise(spec);
        String key = normalised.isEmpty() ? defaultSpec : normalised;
        EconomyBackends state = backends.get();
        if (state == null) {
            if (warnedUnwired.compareAndSet(false, true)) {
                log.warn("event=currency_unwired spec={} (economy not yet wired)", key);
            }
            return CurrencyProvider.unavailable(key);
        }
        return cache.computeIfAbsent(key, resolvedKey -> build(resolvedKey, state));
    }

    public String defaultCurrency() {
        return defaultSpec;
    }

    private CurrencyProvider build(String spec, EconomyBackends state) {
        Optional<Currency> configured = currencyId(spec).flatMap(state.currencies()::find);
        if (configured.isPresent()) {
            return configuredCurrency(spec, state, configured.get());
        }
        Optional<CurrencyBackend> backend = state.backends().find(spec);
        if (backend.isPresent()) {
            return synthetic(spec, backend.get());
        }
        log.warn("event=currency_unknown spec={}", spec);
        return CurrencyProvider.unavailable(spec);
    }

    private CurrencyProvider configuredCurrency(String spec, EconomyBackends state, Currency currency) {
        Optional<CurrencyBackend> backend = state.backends().find(currency.backendId());
        if (backend.isPresent()) {
            return new BackedCurrencyProvider(spec, backend.get(), currency);
        }
        log.warn("event=currency_backend_missing spec={} backend={}", spec, currency.backendId());
        return CurrencyProvider.unavailable(spec);
    }

    private CurrencyProvider synthetic(String spec, CurrencyBackend backend) {
        Optional<CurrencyId> id = currencyId(spec.replace(':', '-'));
        if (id.isEmpty()) {
            log.warn("event=currency_unknown spec={}", spec);
            return CurrencyProvider.unavailable(spec);
        }
        int precision = backend.precision() == Precision.INTEGRAL ? 0 : 2;
        Currency currency = Currency.builder(id.get())
                .symbol("")
                .precision(precision)
                .max(UNBOUNDED_MAX)
                .build();
        return new BackedCurrencyProvider(spec, backend, currency);
    }

    private static Optional<CurrencyId> currencyId(String spec) {
        try {
            return Optional.of(CurrencyId.of(spec));
        } catch (IllegalArgumentException notACurrencyId) {
            return Optional.empty();
        }
    }

    private static String normalise(String spec) {
        String trimmed = spec.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        int colon = trimmed.indexOf(':');
        if (colon < 0) {
            return trimmed.toLowerCase(Locale.ROOT);
        }
        String head = trimmed.substring(0, colon).toLowerCase(Locale.ROOT);
        return head + ":" + trimmed.substring(colon + 1);
    }
}
