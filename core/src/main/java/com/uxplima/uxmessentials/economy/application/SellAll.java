package com.uxplima.uxmessentials.economy.application;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class SellAll {

    private final EconomyProvider economy;
    private final WorthSource worth;
    private final EconomyNotifier notifier;
    private final Currency defaultCurrency;
    private final java.util.Collection<Currency> currencies;
    private final Logger log;

    public SellAll(
            EconomyProvider economy,
            WorthSource worth,
            EconomyNotifier notifier,
            Currency defaultCurrency,
            java.util.Collection<Currency> currencies,
            Logger log) {
        this.economy = Objects.requireNonNull(economy, "economy");
        this.worth = Objects.requireNonNull(worth, "worth");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
        this.defaultCurrency = Objects.requireNonNull(defaultCurrency, "defaultCurrency");
        this.currencies = java.util.List.copyOf(currencies);
        this.log = Objects.requireNonNull(log, "log");
    }

    public Optional<Set<String>> priced(PlayerRef seller, Collection<String> materials) {
        Objects.requireNonNull(seller, "seller");
        Objects.requireNonNull(materials, "materials");
        Set<String> priced = new LinkedHashSet<>();
        try {
            for (String material : materials) {
                if (worth.unitPrice(material).isPresent()) {
                    priced.add(material);
                }
            }
        } catch (RuntimeException failure) {
            log.error("event=sellall_worth_failed seller=" + seller.uuid(), failure);
            notifySafely(seller, () -> notifier.send(seller, EconomyMessageKey.SELL_FAILED));
            return Optional.empty();
        }
        return Optional.of(priced);
    }

    public SellAllOutcome sellAll(PlayerRef seller, Map<String, Integer> materials) {
        return sellAll(seller, materials, paid -> {});
    }

    public SellAllOutcome sellAll(
            PlayerRef seller, Map<String, Integer> materials, Consumer<Map<String, Integer>> onPaid) {
        Objects.requireNonNull(seller, "seller");
        Objects.requireNonNull(materials, "materials");
        Objects.requireNonNull(onPaid, "onPaid");

        Map<Currency, Bucket> pricedByCurrency = groupByCurrency(materials);
        if (pricedByCurrency.isEmpty()) {
            notifier.send(seller, EconomyMessageKey.SELL_NOTHING_TO_SELL);
            return SellAllOutcome.refused();
        }

        Map<String, Integer> sold = new LinkedHashMap<>();
        Map<Currency, Money> proceeds = new LinkedHashMap<>();
        boolean failed = false;
        for (Map.Entry<Currency, Bucket> bucket : pricedByCurrency.entrySet()) {
            try {
                creditCurrency(seller, bucket.getKey(), bucket.getValue(), sold, proceeds, onPaid);
            } catch (RuntimeException failure) {
                log.error(
                        "event=sellall_credit_failed seller=" + seller.uuid() + " currency="
                                + bucket.getKey().id().value(),
                        failure);
                failed = true;
            }
        }
        if (failed) {
            notifySafely(seller, () -> notifier.send(seller, EconomyMessageKey.SELL_FAILED));
        }
        if (proceeds.isEmpty()) {
            return SellAllOutcome.refused();
        }
        notifySafely(
                seller,
                () -> notifier.send(
                        seller,
                        EconomyMessageKey.SELLALL_SUMMARY,
                        Map.of("count", Integer.toString(sold.size()), "amount", notifier.amounts(proceeds.values()))));
        return SellAllOutcome.sold(sold, proceeds);
    }

    private record Bucket(Map<String, Integer> stacks, BigDecimal total) {}

    private Map<Currency, Bucket> groupByCurrency(Map<String, Integer> materials) {
        Map<Currency, Map<String, Integer>> stacks = new LinkedHashMap<>();
        Map<Currency, BigDecimal> totals = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> stack : materials.entrySet()) {
            int count = stack.getValue();
            if (count <= 0) {
                continue;
            }
            Optional<Worth> unit = worth.unitPrice(stack.getKey());
            if (unit.isEmpty()) {
                continue;
            }
            Currency currency = currencyFor(unit.get());
            stacks.computeIfAbsent(currency, c -> new LinkedHashMap<>()).put(stack.getKey(), count);
            totals.merge(currency, unit.get().amount().multiply(BigDecimal.valueOf(count)), BigDecimal::add);
        }
        Map<Currency, Bucket> grouped = new LinkedHashMap<>();
        stacks.forEach((currency, priced) ->
                grouped.put(currency, new Bucket(priced, totals.getOrDefault(currency, BigDecimal.ZERO))));
        return grouped;
    }

    private void creditCurrency(
            PlayerRef seller,
            Currency currency,
            Bucket bucket,
            Map<String, Integer> sold,
            Map<Currency, Money> proceeds,
            Consumer<Map<String, Integer>> onPaid) {
        Money credit = Money.of(currency, bucket.total());
        Result<Unit, TransferError> credited = economy.credit(seller, credit);
        if (credited.isErr()) {
            notifySafely(
                    seller, () -> notifier.send(seller, credited.errorOrThrow().messageKey()));
            return;
        }
        sold.putAll(bucket.stacks());
        proceeds.put(currency, credit);
        onPaid.accept(bucket.stacks());
    }

    private void notifySafely(PlayerRef seller, Runnable send) {
        try {
            send.run();
        } catch (RuntimeException failure) {
            log.error("event=sellall_notice_failed seller=" + seller.uuid(), failure);
        }
    }

    private Currency currencyFor(Worth unit) {
        return currencies.stream()
                .filter(c -> c.id().value().equalsIgnoreCase(unit.currencyId()))
                .findFirst()
                .orElse(defaultCurrency);
    }
}
