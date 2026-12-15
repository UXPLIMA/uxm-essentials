package com.uxplima.uxmessentials.economy.adapter.outbound;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.application.MoneyFormat;
import com.uxplima.uxmessentials.economy.application.UncountedMoney;
import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.application.port.PendingTransactionRepository;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.ranks.application.port.OwedCredits;
import com.uxplima.uxmessentials.ranks.application.port.RankEconomy;
import com.uxplima.uxmessentials.shared.adapter.outbound.AbstractProviderEconomy;
import com.uxplima.uxmessentials.shared.adapter.outbound.ChargeReceipts;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ProviderRankEconomy extends AbstractProviderEconomy implements RankEconomy, OwedCredits {

    private final PendingTransactionRepository pending;

    public ProviderRankEconomy(
            EconomyProvider economy,
            Currency currency,
            Optional<ChargeReceipts> receipts,
            PendingTransactionRepository pending) {
        super(economy, currency, receipts);
        this.pending = Objects.requireNonNull(pending, "pending");
    }

    @Override
    public boolean deposit(PlayerRef who, BigDecimal amount, String currencyId) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(amount, "amount");
        Currency target = resolve(currencyId);
        return UncountedMoney.call(() -> economy().credit(who, Money.of(target, amount)))
                .isOk();
    }

    @Override
    public void owe(PlayerRef who, BigDecimal amount, String currencyId) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(amount, "amount");
        pending.queueCredit(who, resolve(currencyId).id().value(), amount);
    }

    @Override
    public String format(BigDecimal amount, String currencyId) {
        Objects.requireNonNull(amount, "amount");
        return MoneyFormat.withSymbol(Money.of(resolve(currencyId), amount));
    }

    @Override
    protected MessageKey chargeLabel() {
        return EconomyMessageKey.CHARGE_RANK;
    }
}
