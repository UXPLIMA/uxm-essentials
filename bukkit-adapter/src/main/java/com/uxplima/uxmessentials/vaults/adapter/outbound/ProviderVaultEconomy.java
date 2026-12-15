package com.uxplima.uxmessentials.vaults.adapter.outbound;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.adapter.outbound.ChargeReceipts;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.application.port.VaultEconomy;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ProviderVaultEconomy implements VaultEconomy {

    private final EconomyProvider economy;
    private final Currency currency;
    private final Optional<ChargeReceipts> receipts;

    public ProviderVaultEconomy(EconomyProvider economy, Currency currency, Optional<ChargeReceipts> receipts) {
        this.economy = Objects.requireNonNull(economy, "economy");
        this.currency = Objects.requireNonNull(currency, "currency");
        this.receipts = Objects.requireNonNull(receipts, "receipts");
    }

    @Override
    public boolean canAfford(PlayerRef who, BigDecimal amount) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(amount, "amount");
        return !economy.balance(who, currency).isLessThan(Money.of(currency, amount));
    }

    @Override
    public boolean withdraw(PlayerRef who, BigDecimal amount) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(amount, "amount");
        Money charge = Money.of(currency, amount);
        if (economy.debit(who, charge).isErr()) {
            return false;
        }
        receipts.ifPresent(receipt -> receipt.charged(who, charge, EconomyMessageKey.CHARGE_VAULT));
        return true;
    }

    @Override
    public boolean deposit(PlayerRef who, BigDecimal amount, String currencyId) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(amount, "amount");
        Objects.requireNonNull(currencyId, "currencyId");
        Optional<Currency> target = currency(currencyId);
        if (target.isEmpty()) {
            return false;
        }
        return com.uxplima.uxmessentials.economy.application.UncountedMoney.call(
                        () -> economy.credit(who, Money.of(target.get(), amount)))
                .isOk();
    }

    @Override
    public String currencyId() {
        return currency.id().value();
    }

    @Override
    public BigDecimal denominate(BigDecimal amount) {
        Objects.requireNonNull(amount, "amount");
        return Money.of(currency, amount).amount();
    }

    private Optional<Currency> currency(String currencyId) {
        if (currency.id().value().equalsIgnoreCase(currencyId)) {
            return Optional.of(currency);
        }
        return economy.currencies().stream()
                .filter(candidate -> candidate.id().value().equalsIgnoreCase(currencyId))
                .findFirst();
    }
}
