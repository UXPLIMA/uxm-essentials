package com.uxplima.uxmessentials.economy.application;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;

public final class Balance {

    private final EconomyProvider economy;
    private final EconomyNotifier notifier;

    public Balance(EconomyProvider economy, EconomyNotifier notifier) {
        this.economy = Objects.requireNonNull(economy, "economy");
        this.notifier = Objects.requireNonNull(notifier, "notifier");
    }

    public Money own(PlayerRef viewer, Currency currency) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(currency, "currency");
        Money balance = economy.balance(viewer, currency);
        notifier.send(viewer, EconomyMessageKey.WALLET_BALANCE, Map.of("amount", notifier.amount(balance)));
        return balance;
    }

    public Money other(PlayerRef viewer, PlayerRef target, Currency currency) {
        Objects.requireNonNull(viewer, "viewer");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(currency, "currency");
        Money balance = economy.balance(target, currency);
        notifier.send(
                viewer,
                EconomyMessageKey.WALLET_BALANCE_OTHER,
                Map.of("player", target.name(), "amount", notifier.amount(balance)));
        return balance;
    }
}
