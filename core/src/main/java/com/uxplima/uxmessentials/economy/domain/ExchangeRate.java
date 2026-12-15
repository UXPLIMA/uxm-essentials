package com.uxplima.uxmessentials.economy.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

public final class ExchangeRate {

    private final CurrencyId source;
    private final CurrencyId target;
    private final BigDecimal rate;
    private final BigDecimal feePercent;

    public ExchangeRate(CurrencyId source, CurrencyId target, BigDecimal rate, BigDecimal feePercent) {
        this.source = Objects.requireNonNull(source, "source");
        this.target = Objects.requireNonNull(target, "target");
        this.rate = Objects.requireNonNull(rate, "rate");
        this.feePercent = Objects.requireNonNull(feePercent, "feePercent");
        if (rate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Exchange rate must be positive: " + rate);
        }
        if (feePercent.compareTo(BigDecimal.ZERO) < 0 || feePercent.compareTo(BigDecimal.ONE) >= 0) {
            throw new IllegalArgumentException(
                    "Fee percent must be between 0 (inclusive) and 1 (exclusive): " + feePercent);
        }
    }

    public CurrencyId source() {
        return source;
    }

    public CurrencyId target() {
        return target;
    }

    public BigDecimal rate() {
        return rate;
    }

    public BigDecimal feePercent() {
        return feePercent;
    }

    public Optional<BigDecimal> calculateTargetAmount(BigDecimal sourceAmount, int targetPrecision) {
        Objects.requireNonNull(sourceAmount, "sourceAmount");
        BigDecimal gross = sourceAmount.multiply(rate);
        if (feePercent.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal fee = gross.multiply(feePercent);
            gross = gross.subtract(fee);
        }
        BigDecimal target = gross.setScale(targetPrecision, RoundingMode.DOWN);
        return target.signum() <= 0 ? Optional.empty() : Optional.of(target);
    }
}
