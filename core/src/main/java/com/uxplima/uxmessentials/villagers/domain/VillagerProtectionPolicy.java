package com.uxplima.uxmessentials.villagers.domain;

import java.util.Objects;

public record VillagerProtectionPolicy(
        boolean enabled,
        boolean all,
        boolean fromZombies,
        boolean fromLightning,
        boolean fromDamage,
        boolean noDespawn) {

    public boolean cancels(boolean protectedMark, VillagerThreat threat) {
        Objects.requireNonNull(threat, "threat");
        if (!enabled || !inScope(protectedMark)) {
            return false;
        }
        return switch (threat) {
            case ZOMBIE_CONVERSION -> fromZombies;
            case LIGHTNING -> fromLightning;
            case DAMAGE -> fromDamage;
            case DESPAWN -> noDespawn;
        };
    }

    public boolean protectsDespawn(boolean protectedMark) {
        return cancels(protectedMark, VillagerThreat.DESPAWN);
    }

    private boolean inScope(boolean protectedMark) {
        return all || protectedMark;
    }
}
