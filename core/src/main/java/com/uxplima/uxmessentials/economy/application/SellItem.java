package com.uxplima.uxmessentials.economy.application;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class SellItem {

    private final EconomyProvider economy;
    private final WorthSource worth;
    private final EconomyNotifier notifier;
    private final Currency defaultCurrency;
    private final java.util.Collection<Currency> currencies;
    private final Logger log;

    public SellItem(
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

    public SellOutcome sell(PlayerRef seller, String material, int amount) {
        return sell(seller, material, amount, () -> {});
    }

    public SellOutcome sell(PlayerRef seller, String material, int amount, Runnable onPaid) {
        Objects.requireNonNull(seller, "seller");
        Objects.requireNonNull(material, "material");
        Objects.requireNonNull(onPaid, "onPaid");
        if (amount <= 0) {
            notifier.send(seller, EconomyMessageKey.SELL_NOTHING_TO_SELL);
            return SellOutcome.refused();
        }
        Optional<Worth> unit = worth.unitPrice(material);
        if (unit.isEmpty()) {
            notifier.send(seller, EconomyMessageKey.SELL_NOT_SELLABLE, Map.of("item", material));
            return SellOutcome.refused();
        }
        Currency itemCurrency = currencies.stream()
                .filter(c -> c.id().value().equalsIgnoreCase(unit.get().currencyId()))
                .findFirst()
                .orElse(defaultCurrency);
        Money proceeds = Money.of(itemCurrency, unit.get().amount().multiply(BigDecimal.valueOf(amount)));
        Result<Unit, TransferError> credited = economy.credit(seller, proceeds);
        if (credited.isErr()) {
            notifier.send(seller, credited.errorOrThrow().messageKey());
            return SellOutcome.refused();
        }
        onPaid.run();
        try {
            notifier.send(
                    seller,
                    EconomyMessageKey.SELL_SOLD,
                    Map.of("count", Integer.toString(amount), "item", material, "amount", notifier.amount(proceeds)));
        } catch (RuntimeException failure) {
            log.error("event=sell_notice_failed seller=" + seller.uuid() + " item=" + material, failure);
        }
        return SellOutcome.sold(proceeds);
    }
}
