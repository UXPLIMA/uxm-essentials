package com.uxplima.uxmessentials.scenario;

import org.bukkit.inventory.InventoryHolder;

import org.jspecify.annotations.Nullable;
import org.mockbukkit.mockbukkit.inventory.AnvilInventoryMock;

final class ScenarioAnvil extends AnvilInventoryMock {

    ScenarioAnvil(@Nullable InventoryHolder holder) {
        super(holder);
    }

    @Override
    public @Nullable InventoryHolder getHolder(boolean useSnapshot) {
        return getHolder();
    }
}
