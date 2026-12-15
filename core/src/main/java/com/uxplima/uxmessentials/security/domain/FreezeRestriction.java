package com.uxplima.uxmessentials.security.domain;

import java.util.Locale;
import java.util.Optional;

public enum FreezeRestriction {
    MOVE,

    COMMANDS,

    CHAT,

    INTERACT,

    DROP,

    PICKUP,

    BLOCK_EDIT,

    DAMAGE_TAKEN,

    DAMAGE_DEALT,

    MOB_TARGETING,

    TELEPORT,

    INVENTORY,

    CONSUME,

    HUNGER;

    public String configKey() {
        return name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    public static Optional<FreezeRestriction> byKey(String key) {
        String normalised = key.strip().toLowerCase(Locale.ROOT).replace('-', '_');
        for (FreezeRestriction restriction : values()) {
            if (restriction.name().toLowerCase(Locale.ROOT).equals(normalised)) {
                return Optional.of(restriction);
            }
        }
        return Optional.empty();
    }
}
