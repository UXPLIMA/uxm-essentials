package com.uxplima.uxmessentials.economy.application;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;

import com.uxplima.uxmessentials.economy.application.port.BaltopRow;
import com.uxplima.uxmessentials.economy.application.port.CurrencyBackend;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.Precision;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class SerialisingCurrencyBackend implements CurrencyBackend {

    private final CurrencyBackend delegate;

    private final ConcurrentMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    private SerialisingCurrencyBackend(CurrencyBackend delegate) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
    }

    public static CurrencyBackend wrapIfNeeded(CurrencyBackend backend) {
        Objects.requireNonNull(backend, "backend");
        return backend.atomicDebit() ? backend : new SerialisingCurrencyBackend(backend);
    }

    @Override
    public Result<Unit, TransferError> debit(PlayerRef owner, Money amount) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(amount, "amount");
        ReentrantLock lock = locks.computeIfAbsent(
                owner.uuid() + "|" + amount.currency().id().value(), key -> new ReentrantLock());
        lock.lock();
        try {
            return delegate.debit(owner, amount);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public String id() {
        return delegate.id();
    }

    @Override
    public boolean available() {
        return delegate.available();
    }

    @Override
    public boolean worksOffline() {
        return delegate.worksOffline();
    }

    @Override
    public boolean atomicDebit() {
        return false;
    }

    @Override
    public Precision precision() {
        return delegate.precision();
    }

    @Override
    public Money balance(PlayerRef owner, Currency currency) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(currency, "currency");
        return delegate.balance(owner, currency);
    }

    @Override
    public Result<Unit, TransferError> credit(PlayerRef owner, Money amount) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(amount, "amount");
        return delegate.credit(owner, amount);
    }

    @Override
    public List<BaltopRow> top(Currency currency, int limit) {
        Objects.requireNonNull(currency, "currency");
        return delegate.top(currency, limit);
    }
}
