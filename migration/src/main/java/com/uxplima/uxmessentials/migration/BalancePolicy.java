package com.uxplima.uxmessentials.migration;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public enum BalancePolicy {
    SKIP_IF_PRESENT,
    OVERWRITE;

    public static BalancePolicy defaultPolicy() {
        return SKIP_IF_PRESENT;
    }

    public static Optional<BalancePolicy> parse(String raw) {
        Objects.requireNonNull(raw, "raw");
        return switch (raw.strip().toLowerCase(Locale.ROOT)) {
            case "skip-if-present" -> Optional.of(SKIP_IF_PRESENT);
            case "overwrite" -> Optional.of(OVERWRITE);
            default -> Optional.empty();
        };
    }
}
