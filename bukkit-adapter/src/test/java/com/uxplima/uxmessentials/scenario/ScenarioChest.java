package com.uxplima.uxmessentials.scenario;

import org.bukkit.inventory.InventoryHolder;

import org.jspecify.annotations.Nullable;
import org.mockbukkit.mockbukkit.inventory.ChestInventoryMock;

final class ScenarioChest extends ChestInventoryMock {

    ScenarioChest(@Nullable InventoryHolder holder, int size) {
        super(holder, size);
    }

    @Override
    public @Nullable InventoryHolder getHolder(boolean useSnapshot) {
        return getHolder();
    }
}
