package com.uxplima.uxmessentials.shared.adapter.outbound;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public abstract class AbstractProviderEconomy {

    private final EconomyProvider economy;
    private final Currency currency;
    private final Optional<ChargeReceipts> receipts;

    protected AbstractProviderEconomy(EconomyProvider economy, Currency currency) {
        this(economy, currency, Optional.empty());
    }

    protected AbstractProviderEconomy(EconomyProvider economy, Currency currency, Optional<ChargeReceipts> receipts) {
        this.economy = Objects.requireNonNull(economy, "economy");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.receipts = Objects.requireNonNull(receipts, "receipts");
    }

    public boolean canAfford(PlayerRef who, BigDecimal amount, String currencyId) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(amount, "amount");
        Currency target = resolve(currencyId);
        return !economy.balance(who, target).isLessThan(Money.of(target, amount));
    }

    public boolean withdraw(PlayerRef who, BigDecimal amount, String currencyId) {
        return debit(who, amount, currencyId).isPresent();
    }

    public Optional<String> debit(PlayerRef who, BigDecimal amount, String currencyId) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(amount, "amount");
        Currency target = resolve(currencyId);
        Money charge = Money.of(target, amount);
        if (economy.debit(who, charge).isErr()) {
            return Optional.empty();
        }
        receipts.ifPresent(receipt -> receipt.charged(who, charge, chargeLabel()));
        return Optional.of(target.id().value());
    }

    protected boolean refundExactly(PlayerRef who, BigDecimal amount, String currencyId) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyId, "currencyId");
        return named(currencyId)
                .map(c -> economy.credit(who, Money.of(c, amount)).isOk())
                .orElse(false);
    }

    protected abstract MessageKey chargeLabel();

    protected EconomyProvider economy() {
        return economy;
    }

    protected Currency resolve(String currencyId) {
        Objects.requireNonNull(currencyId, "currencyId");
        return named(currencyId).orElse(currency);
    }

    private Optional<Currency> named(String currencyId) {
        if (currencyId.equalsIgnoreCase("default")) {
            return Optional.of(currency);
        }
        return economy.currencies().stream()
                .filter(c -> c.id().value().equalsIgnoreCase(currencyId))
                .findFirst();
    }
}
