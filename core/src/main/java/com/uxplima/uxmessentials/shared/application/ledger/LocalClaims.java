package com.uxplima.uxmessentials.shared.application.ledger;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

public record LocalClaims(Set<String> kits, Map<String, Long> cooldowns) {

    public LocalClaims {
        kits = Set.copyOf(Objects.requireNonNull(kits, "kits"));
        cooldowns = Map.copyOf(Objects.requireNonNull(cooldowns, "cooldowns"));
    }

    public boolean isEmpty() {
        return kits.isEmpty() && cooldowns.isEmpty();
    }
}
