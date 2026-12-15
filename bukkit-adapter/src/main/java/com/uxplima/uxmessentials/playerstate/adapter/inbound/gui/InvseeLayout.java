package com.uxplima.uxmessentials.playerstate.adapter.inbound.gui;

import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class InvseeLayout {

    static final int MAIN_SLOTS = 36;
    static final int ARMOUR_START = 36;
    static final int ARMOUR_END = 40;
    static final int OFFHAND_SLOT = 40;

    static final int SLOT_COUNT = OFFHAND_SLOT + 1;

    private InvseeLayout() {}

    static @Nullable ItemStack[] fromPlayer(Player target) {
        Objects.requireNonNull(target, "target");
        @Nullable ItemStack[] slots = new ItemStack[SLOT_COUNT];
        for (int slot = 0; slot < SLOT_COUNT; slot++) {
            slots[slot] = clone(liveSlot(target, slot));
        }
        return slots;
    }

    static @Nullable ItemStack liveSlot(Player target, int slot) {
        PlayerInventory live = target.getInventory();
        return switch (slot) {
            case ARMOUR_START -> live.getBoots();
            case ARMOUR_START + 1 -> live.getLeggings();
            case ARMOUR_START + 2 -> live.getChestplate();
            case ARMOUR_START + 3 -> live.getHelmet();
            case OFFHAND_SLOT -> live.getItemInOffHand();
            default -> live.getItem(slot);
        };
    }

    static void setLiveSlot(Player target, int slot, @Nullable ItemStack item) {
        PlayerInventory live = target.getInventory();
        ItemStack copy = clone(item);
        switch (slot) {
            case ARMOUR_START -> live.setBoots(copy);
            case ARMOUR_START + 1 -> live.setLeggings(copy);
            case ARMOUR_START + 2 -> live.setChestplate(copy);
            case ARMOUR_START + 3 -> live.setHelmet(copy);
            case OFFHAND_SLOT -> live.setItemInOffHand(copy == null ? new ItemStack(Material.AIR) : copy);
            default -> live.setItem(slot, copy);
        }
    }

    private static @Nullable ItemStack clone(@Nullable ItemStack stack) {
        return stack == null || stack.getType().isAir() ? null : stack.clone();
    }
}
