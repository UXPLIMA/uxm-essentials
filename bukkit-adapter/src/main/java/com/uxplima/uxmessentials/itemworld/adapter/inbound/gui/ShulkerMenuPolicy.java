package com.uxplima.uxmessentials.itemworld.adapter.inbound.gui;

import org.bukkit.Tag;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class ShulkerMenuPolicy {

    private ShulkerMenuPolicy() {}

    static boolean clickBlocked(InventoryClickEvent event, int sourceSlot) {
        return touchesSource(event, sourceSlot) || nestsShulker(event);
    }

    static boolean dragBlocked(InventoryDragEvent event, int sourceSlot) {
        int topSize = event.getView().getTopInventory().getSize();
        if (event.getRawSlots().contains(rawSourceSlot(topSize, sourceSlot))) {
            return true;
        }
        boolean intoView = event.getRawSlots().stream().anyMatch(raw -> raw < topSize);
        return intoView && isShulker(event.getOldCursor());
    }

    private static boolean touchesSource(InventoryClickEvent event, int sourceSlot) {
        int topSize = event.getView().getTopInventory().getSize();
        return event.getRawSlot() == rawSourceSlot(topSize, sourceSlot) || event.getHotbarButton() == sourceSlot;
    }

    private static boolean nestsShulker(InventoryClickEvent event) {
        int topSize = event.getView().getTopInventory().getSize();
        if (event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            return event.getRawSlot() >= topSize && isShulker(event.getCurrentItem());
        }
        if (event.getRawSlot() < topSize) {
            return isShulker(event.getCursor()) || isShulker(hotbarItem(event));
        }
        return false;
    }

    private static int rawSourceSlot(int topSize, int sourceSlot) {
        return topSize + 27 + sourceSlot;
    }

    private static @Nullable ItemStack hotbarItem(InventoryClickEvent event) {
        int button = event.getHotbarButton();
        if (button < 0 || !(event.getWhoClicked() instanceof Player player)) {
            return null;
        }
        return player.getInventory().getItem(button);
    }

    static boolean isShulker(@Nullable ItemStack item) {
        return item != null && Tag.SHULKER_BOXES.isTagged(item.getType());
    }
}
