package com.uxplima.uxmessentials.staff.domain;

import java.util.Objects;

public record SavedLoadout(
        LoadoutBlob inventory,
        LoadoutBlob armor,
        LoadoutBlob offhand,
        int heldSlot,
        int expLevel,
        float expProgress,
        String gameMode,
        boolean flying,
        boolean allowFlight,
        LoadoutBlob potionEffects,
        boolean vanishedBefore) {

    public SavedLoadout {
        Objects.requireNonNull(inventory, "inventory");
        Objects.requireNonNull(armor, "armor");
        Objects.requireNonNull(offhand, "offhand");
        Objects.requireNonNull(gameMode, "gameMode");
        Objects.requireNonNull(potionEffects, "potionEffects");
        if (heldSlot < 0 || heldSlot > 8) {
            throw new IllegalArgumentException("heldSlot must be 0..8: " + heldSlot);
        }
        if (gameMode.isBlank()) {
            throw new IllegalArgumentException("gameMode must not be blank");
        }
    }
}
