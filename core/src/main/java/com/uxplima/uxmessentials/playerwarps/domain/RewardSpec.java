package com.uxplima.uxmessentials.playerwarps.domain;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

public record RewardSpec(Optional<BigDecimal> money, String currencyId, Optional<String> command) {

    public RewardSpec {
        Objects.requireNonNull(money, "money");
        Objects.requireNonNull(currencyId, "currencyId");
        Objects.requireNonNull(command, "command");
        money.ifPresent(amount -> {
            if (amount.signum() <= 0) {
                throw new IllegalArgumentException("reward money must be strictly positive when present: " + amount);
            }
        });
    }

    public static RewardSpec none() {
        return new RewardSpec(Optional.empty(), "default", Optional.empty());
    }

    public static RewardSpec of(BigDecimal money, String currencyId, String command) {
        Optional<BigDecimal> amount = money != null && money.signum() > 0 ? Optional.of(money) : Optional.empty();
        Optional<String> template =
                command != null && !command.isBlank() ? Optional.of(command.strip()) : Optional.empty();
        return new RewardSpec(amount, currencyId == null ? "default" : currencyId, template);
    }

    public boolean isEmpty() {
        return money.isEmpty() && command.isEmpty();
    }
}
