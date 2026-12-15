package com.uxplima.uxmessentials.economy.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.Money;

public record TaxPolicy(boolean enabled, BigDecimal percent, BigDecimal flat) {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    public TaxPolicy {
        Objects.requireNonNull(percent, "percent");
        Objects.requireNonNull(flat, "flat");
        if (percent.signum() < 0) {
            throw new IllegalArgumentException("tax percent must not be negative: " + percent);
        }
        if (flat.signum() < 0) {
            throw new IllegalArgumentException("tax flat must not be negative: " + flat);
        }
    }

    public static TaxPolicy disabled() {
        return new TaxPolicy(false, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public Money tax(Money gross) {
        Objects.requireNonNull(gross, "gross");
        if (!enabled) {
            return Money.zero(gross.currency());
        }
        int scale = gross.currency().precision() + 4;
        BigDecimal fromPercent = gross.amount().multiply(percent).divide(ONE_HUNDRED, scale, RoundingMode.HALF_UP);
        BigDecimal raw = fromPercent.add(flat).min(gross.amount());
        if (raw.signum() <= 0) {
            return Money.zero(gross.currency());
        }
        return Money.of(gross.currency(), raw);
    }
}
