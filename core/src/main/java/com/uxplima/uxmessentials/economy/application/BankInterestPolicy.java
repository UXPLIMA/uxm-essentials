package com.uxplima.uxmessentials.economy.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.economy.domain.Money;

public record BankInterestPolicy(boolean enabled, Duration interval, List<Tier> tiers) {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    public record Tier(BigDecimal minBalance, BigDecimal ratePercent) {
        public Tier {
            Objects.requireNonNull(minBalance, "minBalance");
            Objects.requireNonNull(ratePercent, "ratePercent");
        }
    }

    public BankInterestPolicy {
        Objects.requireNonNull(interval, "interval");
        Objects.requireNonNull(tiers, "tiers");
        List<Tier> sorted = new ArrayList<>(tiers);
        sorted.sort(Comparator.comparing(Tier::minBalance));
        tiers = List.copyOf(sorted);
    }

    public static BankInterestPolicy disabled() {
        return new BankInterestPolicy(false, Duration.ofHours(24), List.of());
    }

    public Money interestOn(Money balance) {
        Objects.requireNonNull(balance, "balance");
        if (!enabled) {
            return Money.zero(balance.currency());
        }
        BigDecimal rate = rateFor(balance.amount());
        if (rate.signum() <= 0) {
            return Money.zero(balance.currency());
        }
        int scale = balance.currency().precision() + 4;
        BigDecimal interest = balance.amount().multiply(rate).divide(ONE_HUNDRED, scale, RoundingMode.HALF_UP);
        if (interest.signum() <= 0) {
            return Money.zero(balance.currency());
        }
        return Money.of(balance.currency(), interest);
    }

    private BigDecimal rateFor(BigDecimal amount) {
        BigDecimal rate = BigDecimal.ZERO;
        for (Tier tier : tiers) {
            if (amount.compareTo(tier.minBalance()) >= 0) {
                rate = tier.ratePercent();
            }
        }
        return rate;
    }
}
