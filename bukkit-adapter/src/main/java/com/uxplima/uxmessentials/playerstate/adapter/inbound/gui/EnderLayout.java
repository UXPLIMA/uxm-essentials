package com.uxplima.uxmessentials.playerstate.adapter.inbound.gui;

import java.util.Objects;

import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class EnderLayout {

    static final int SIZE = 27;

    private EnderLayout() {}

    static @Nullable ItemStack[] fromPlayer(Player target) {
        Objects.requireNonNull(target, "target");
        Inventory chest = target.getEnderChest();
        @Nullable ItemStack[] slots = new ItemStack[SIZE];
        for (int slot = 0; slot < SIZE && slot < chest.getSize(); slot++) {
            slots[slot] = clone(chest.getItem(slot));
        }
        return slots;
    }

    static @Nullable ItemStack liveSlot(Player target, int slot) {
        return target.getEnderChest().getItem(slot);
    }

    static void setLiveSlot(Player target, int slot, @Nullable ItemStack item) {
        target.getEnderChest().setItem(slot, clone(item));
    }

    private static @Nullable ItemStack clone(@Nullable ItemStack stack) {
        return stack == null || stack.getType().isAir() ? null : stack.clone();
    }
}
