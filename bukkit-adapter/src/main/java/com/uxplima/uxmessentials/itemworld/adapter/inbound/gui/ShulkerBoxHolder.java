package com.uxplima.uxmessentials.itemworld.adapter.inbound.gui;

import java.util.Objects;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class ShulkerBoxHolder implements InventoryHolder {

    private final PlayerRef owner;
    private final int sourceSlot;
    private @Nullable Inventory inventory;

    ShulkerBoxHolder(PlayerRef owner, int sourceSlot) {
        this.owner = Objects.requireNonNull(owner, "owner");
        if (sourceSlot < 0 || sourceSlot > 8) {
            throw new IllegalArgumentException("source shulker must sit in a hotbar slot (0-8): " + sourceSlot);
        }
        this.sourceSlot = sourceSlot;
    }

    PlayerRef owner() {
        return owner;
    }

    int sourceSlot() {
        return sourceSlot;
    }

    void attach(Inventory built) {
        this.inventory = Objects.requireNonNull(built, "built");
    }

    @Override
    public Inventory getInventory() {
        Inventory built = inventory;
        if (built == null) {
            throw new IllegalStateException("shulker view inventory not attached yet");
        }
        return built;
    }
}
