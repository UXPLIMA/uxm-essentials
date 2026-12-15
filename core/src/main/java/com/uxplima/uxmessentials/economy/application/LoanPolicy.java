package com.uxplima.uxmessentials.economy.application;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;

public record LoanPolicy(
        BigDecimal limitMultiplier,
        BigDecimal interestMax,
        BigDecimal interestSpan,
        Duration installmentCycle,
        int onTimeManualDelta,
        int onTimeAutoDelta,
        int missedDelta,
        int scoreFloor,
        int scoreCeiling) {

    public LoanPolicy {
        Objects.requireNonNull(limitMultiplier, "limitMultiplier");
        Objects.requireNonNull(interestMax, "interestMax");
        Objects.requireNonNull(interestSpan, "interestSpan");
        Objects.requireNonNull(installmentCycle, "installmentCycle");
        if (limitMultiplier.signum() < 0) {
            throw new IllegalArgumentException("limit multiplier must not be negative");
        }
        if (interestMax.signum() < 0 || interestSpan.signum() < 0) {
            throw new IllegalArgumentException("interest figures must not be negative");
        }
        if (installmentCycle.isZero() || installmentCycle.isNegative()) {
            throw new IllegalArgumentException("installment cycle must be positive");
        }
        if (scoreFloor < 0 || scoreCeiling < scoreFloor) {
            throw new IllegalArgumentException(
                    "score bounds invalid: floor=" + scoreFloor + " ceiling=" + scoreCeiling);
        }
    }

    public static LoanPolicy defaults() {
        return new LoanPolicy(
                new BigDecimal("1000"),
                new BigDecimal("0.22"),
                new BigDecimal("0.20"),
                Duration.ofHours(24),
                25,
                10,
                -50,
                100,
                1000);
    }

    public BigDecimal interestFor(int creditScore) {
        BigDecimal span = new BigDecimal(scoreCeiling - scoreFloor);
        if (span.signum() == 0) {
            return interestMax;
        }
        BigDecimal clamped = new BigDecimal(Math.max(scoreFloor, Math.min(scoreCeiling, creditScore)) - scoreFloor);
        BigDecimal fraction = clamped.divide(span, 6, java.math.RoundingMode.HALF_UP);
        return interestMax.subtract(fraction.multiply(interestSpan));
    }

    public BigDecimal limitFor(int creditScore) {
        return new BigDecimal(creditScore).multiply(limitMultiplier);
    }
}
