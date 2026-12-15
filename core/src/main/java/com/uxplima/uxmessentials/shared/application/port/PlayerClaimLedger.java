package com.uxplima.uxmessentials.shared.application.port;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public interface PlayerClaimLedger {

    Claims load(UUID player, long now);

    Set<String> kits(UUID player);

    boolean claimKit(UUID player, String kit, long claimedAt);

    void releaseKit(UUID player, String kit);

    void releaseAllKits(UUID player);

    void saveCooldown(UUID player, String scope, long readyAt);

    record Claims(Set<String> kits, Map<String, Long> cooldowns) {

        public Claims {
            kits = Set.copyOf(Objects.requireNonNull(kits, "kits"));
            cooldowns = Map.copyOf(Objects.requireNonNull(cooldowns, "cooldowns"));
        }

        public static Claims none() {
            return new Claims(Set.of(), Map.of());
        }
    }
}
