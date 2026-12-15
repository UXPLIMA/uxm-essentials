package com.uxplima.uxmessentials.economy.application;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.economy.application.port.WalletRepository;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.ExchangeRate;
import com.uxplima.uxmessentials.economy.domain.ExchangeRegistry;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.economy.domain.TransferError;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.shared.domain.Result;
import com.uxplima.uxmessentials.shared.domain.Unit;

public final class ExchangeService {

    private final WalletRepository walletRepository;
    private final ExchangeRegistry exchangeRegistry;
    private final boolean nativeLedger;

    public ExchangeService(WalletRepository walletRepository, ExchangeRegistry exchangeRegistry, boolean nativeLedger) {
        this.walletRepository = Objects.requireNonNull(walletRepository, "walletRepository");
        this.exchangeRegistry = Objects.requireNonNull(exchangeRegistry, "exchangeRegistry");
        this.nativeLedger = nativeLedger;
    }

    public ExchangeRegistry registry() {
        return exchangeRegistry;
    }

    public ExchangeOutcome exchange(
            PlayerRef player, BigDecimal sourceAmount, Currency sourceCurrency, Currency targetCurrency) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(sourceAmount, "sourceAmount");
        Objects.requireNonNull(sourceCurrency, "sourceCurrency");
        Objects.requireNonNull(targetCurrency, "targetCurrency");

        if (!nativeLedger) {
            return ExchangeOutcome.providerUnsupported();
        }
        if (!sourceCurrency.exchangeAllowed() || !targetCurrency.exchangeAllowed()) {
            return ExchangeOutcome.currencyDisabled();
        }
        BigDecimal debited = sourceCurrency.normalize(sourceAmount);
        if (debited.signum() <= 0) {
            return ExchangeOutcome.failed(TransferError.BELOW_MINIMUM);
        }

        Optional<ExchangeRate> rateOpt = exchangeRegistry.findRate(sourceCurrency.id(), targetCurrency.id());
        if (rateOpt.isEmpty()) {
            return ExchangeOutcome.rateNotFound();
        }

        ExchangeRate rate = rateOpt.get();
        Optional<BigDecimal> targetOpt = rate.calculateTargetAmount(debited, targetCurrency.precision());
        if (targetOpt.isEmpty()) {
            return ExchangeOutcome.failed(TransferError.BELOW_MINIMUM);
        }
        BigDecimal targetAmount = targetOpt.get();

        Money debit = Money.of(sourceCurrency, debited);
        Money credit = Money.of(targetCurrency, targetAmount);
        Result<Unit, TransferError> moved = walletRepository.exchange(player, debit, credit);
        if (moved.isErr()) {
            TransferError err = moved.errorOrThrow();
            return switch (err) {
                case INSUFFICIENT_FUNDS -> ExchangeOutcome.insufficientFunds();
                case BALANCE_MAX_EXCEEDED -> ExchangeOutcome.limitExceeded();
                default -> ExchangeOutcome.failed(err);
            };
        }

        return ExchangeOutcome.success(debited, targetAmount);
    }
}
