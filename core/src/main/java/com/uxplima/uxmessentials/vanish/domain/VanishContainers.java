package com.uxplima.uxmessentials.vanish.domain;

import java.util.Objects;
import java.util.Set;

public final class VanishContainers {

    private static final Set<String> ANIMATED_OPEN = Set.of("CHEST", "ENDER_CHEST", "SHULKER_BOX", "BARREL");

    private VanishContainers() {}

    public static boolean broadcastsOpen(String inventoryTypeName) {
        Objects.requireNonNull(inventoryTypeName, "inventoryTypeName");
        return ANIMATED_OPEN.contains(inventoryTypeName);
    }
}
