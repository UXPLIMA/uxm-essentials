package com.uxplima.uxmessentials.playerwarps.adapter.outbound;

import java.math.BigDecimal;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyId;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.playerwarps.application.port.PlayerWarpEconomy;
import com.uxplima.uxmessentials.playerwarps.domain.ChargeError;
import com.uxplima.uxmessentials.playerwarps.domain.PlayerWarpId;
import com.uxplima.uxmessentials.shared.adapter.outbound.ChargeReceipts;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ReceiptedPlayerWarpEconomy implements PlayerWarpEconomy {

    private final PlayerWarpEconomy delegate;
    private final CurrencyRegistry currencies;
    private final ChargeReceipts receipts;

    public ReceiptedPlayerWarpEconomy(
            PlayerWarpEconomy delegate, CurrencyRegistry currencies, ChargeReceipts receipts) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        this.receipts = Objects.requireNonNull(receipts, "receipts");
    }

    @Override
    public Result<String, ChargeError> charge(PlayerRef payer, BigDecimal price, String currencyId) {
        Result<String, ChargeError> charged = delegate.charge(payer, price, currencyId);
        return report(charged, payer, price, charged.isOk() ? charged.orElseThrow() : currencyId);
    }

    @Override
    public Result<Unit, ChargeError> accrue(PlayerWarpId warp, BigDecimal price, String currencyId) {
        return delegate.accrue(warp, price, currencyId);
    }

    @Override
    public boolean canAfford(PlayerRef who, BigDecimal amount, String currencyId) {
        return delegate.canAfford(who, amount, currencyId);
    }

    @Override
    public Result<Unit, ChargeError> withdraw(PlayerWarpId warp, PlayerRef to) {
        return delegate.withdraw(warp, to);
    }

    @Override
    public boolean canPayOutOffline(PlayerWarpId warp) {
        return delegate.canPayOutOffline(warp);
    }

    @Override
    public Result<Unit, ChargeError> collectRent(
            PlayerWarpId warp, PlayerRef owner, BigDecimal amount, String currencyId) {
        Result<Unit, ChargeError> collected = delegate.collectRent(warp, owner, amount, currencyId);
        return report(collected, owner, amount, currencyId);
    }

    @Override
    public Result<Unit, ChargeError> refund(PlayerRef to, BigDecimal amount, String currencyId) {
        return delegate.refund(to, amount, currencyId);
    }

    @Override
    public Result<Unit, ChargeError> chargeOwner(PlayerRef owner, BigDecimal amount, String currencyId) {
        Result<Unit, ChargeError> charged = delegate.chargeOwner(owner, amount, currencyId);
        return report(charged, owner, amount, currencyId);
    }

    private <T> Result<T, ChargeError> report(
            Result<T, ChargeError> outcome, PlayerRef payer, BigDecimal amount, String currencyId) {
        if (outcome.isOk()) {
            receipts.charged(payer, Money.of(currency(currencyId), amount), EconomyMessageKey.CHARGE_PLAYERWARP);
        }
        return outcome;
    }

    private Currency currency(String currencyId) {
        return currencies.find(CurrencyId.of(currencyId)).orElseGet(currencies::defaultCurrency);
    }
}
