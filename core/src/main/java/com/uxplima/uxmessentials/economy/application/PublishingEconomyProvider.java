package com.uxplima.uxmessentials.economy.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.uxplima.uxmessentials.economy.application.port.BaltopRow;
import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.EconomyError;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.Transaction;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.economy.domain.TransferResult;
import com.uxplima.uxmessentials.economy.domain.event.WalletCredited;
import com.uxplima.uxmessentials.economy.domain.event.WalletDebited;
import com.uxplima.uxmessentials.economy.domain.event.WalletRejected;
import com.uxplima.uxmessentials.shared.application.port.DomainEventPublisher;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PublishingEconomyProvider implements EconomyProvider {

    private final EconomyProvider inner;
    private final DomainEventPublisher events;
    private final Clock clock;
    private final Logger log;

    public PublishingEconomyProvider(EconomyProvider inner, DomainEventPublisher events, Clock clock, Logger log) {
        this.inner = Objects.requireNonNull(inner, "inner");
        this.events = Objects.requireNonNull(events, "events");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.log = Objects.requireNonNull(log, "log");
    }

    public EconomyProvider inner() {
        return inner;
    }

    @Override
    public boolean hasAccount(PlayerRef owner, Currency currency) {
        return inner.hasAccount(owner, currency);
    }

    @Override
    public void ensureAccount(PlayerRef owner, Currency currency) {
        inner.ensureAccount(owner, currency);
    }

    @Override
    public Money balance(PlayerRef owner, Currency currency) {
        return inner.balance(owner, currency);
    }

    @Override
    public Result<Unit, TransferError> credit(PlayerRef owner, Money amount) {
        Result<Unit, TransferError> result = inner.credit(owner, amount);
        afterChange("credit", owner, () -> {
            Instant now = clock.instant();
            Money resulting = inner.balance(owner, amount.currency());
            if (result.isOk()) {
                events.publish(new WalletCredited(
                        owner,
                        amount,
                        resulting,
                        Transaction.credit(owner, amount, resulting, now),
                        now,
                        UncountedMoney.counted()));
            } else if (result.errorOrThrow() == TransferError.BALANCE_MAX_EXCEEDED) {
                events.publish(new WalletRejected(owner, amount, resulting, EconomyError.BALANCE_MAX_EXCEEDED, now));
            }
        });
        return result;
    }

    @Override
    public Result<Unit, TransferError> debit(PlayerRef owner, Money amount) {
        Result<Unit, TransferError> result = inner.debit(owner, amount);
        afterChange("debit", owner, () -> {
            Instant now = clock.instant();
            Money resulting = inner.balance(owner, amount.currency());
            if (result.isOk()) {
                events.publish(new WalletDebited(
                        owner,
                        amount,
                        resulting,
                        Transaction.debit(owner, amount, resulting, now),
                        now,
                        UncountedMoney.counted()));
            } else if (result.errorOrThrow() == TransferError.INSUFFICIENT_FUNDS) {
                events.publish(new WalletRejected(owner, amount, resulting, EconomyError.INSUFFICIENT_FUNDS, now));
            }
        });
        return result;
    }

    @Override
    public TransferResult transfer(PlayerRef from, PlayerRef to, Money amount) {
        TransferResult result = inner.transfer(from, to, amount);
        Instant now = clock.instant();
        switch (result) {
            case TransferResult.Allow(Transaction debit, Transaction credit) -> {
                events.publish(new WalletDebited(from, debit.amount(), debit.resulting(), debit, now, false));
                events.publish(new WalletCredited(to, credit.amount(), credit.resulting(), credit, now, false));
            }
            case TransferResult.InsufficientFunds(Money required, Money available) ->
                events.publish(new WalletRejected(from, required, available, EconomyError.INSUFFICIENT_FUNDS, now));
            case TransferResult.DenyWith denied -> {}
        }
        return result;
    }

    private void afterChange(String change, PlayerRef owner, Runnable publish) {
        try {
            publish.run();
        } catch (RuntimeException failure) {
            log.error("event=economy_publish_failed change=" + change + " owner=" + owner.uuid(), failure);
        }
    }

    @Override
    public List<BaltopRow> top(Currency currency, int limit) {
        return inner.top(currency, limit);
    }

    @Override
    public Set<Currency> currencies() {
        return inner.currencies();
    }
}
