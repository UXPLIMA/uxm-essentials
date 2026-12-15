package com.uxplima.uxmessentials.economy.adapter.outbound;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.application.UncountedMoney;
import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.shared.adapter.outbound.AbstractProviderEconomy;
import com.uxplima.uxmessentials.shared.adapter.outbound.ChargeReceipts;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.message.MessageKey;
import com.uxplima.uxmessentials.trade.application.port.TradeEconomy;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ProviderTradeEconomy extends AbstractProviderEconomy implements TradeEconomy {

    private final Logger logger;

    public ProviderTradeEconomy(
            EconomyProvider economy, Currency defaultCurrency, Logger logger, Optional<ChargeReceipts> receipts) {
        super(economy, defaultCurrency, receipts);
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public boolean withdraw(PlayerRef who, BigDecimal amount, String currencyId) {
        return UncountedMoney.call(() -> super.withdraw(who, amount, currencyId));
    }

    @Override
    public boolean transfer(PlayerRef from, PlayerRef to, BigDecimal amount, String currencyId) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(amount, "amount");
        Currency target = resolve(currencyId);
        return economy().transfer(from, to, Money.of(target, amount)).isOk();
    }

    @Override
    public void deposit(PlayerRef who, BigDecimal amount, String currencyId) {
        Objects.requireNonNull(who, "who");
        Objects.requireNonNull(amount, "amount");
        Currency target = resolve(currencyId);
        if (UncountedMoney.call(() -> economy().credit(who, Money.of(target, amount)))
                .isErr()) {
            logger.warn(
                    "cross-server trade deposit of {} {} to {} was refused by the economy provider",
                    amount,
                    target.id().value(),
                    who.name());
        }
    }

    @Override
    protected MessageKey chargeLabel() {
        return EconomyMessageKey.CHARGE_TRADE;
    }
}
