package com.uxplima.uxmessentials.kits.adapter.inbound.gui;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class KitPreviewListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (holderOf(event.getView().getTopInventory()) == null) {
            return;
        }
        Inventory clicked = event.getClickedInventory();
        Inventory top = event.getView().getTopInventory();
        if (clicked == null || clicked.equals(top) || movesIntoTop(event)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (holderOf(top) == null) {
            return;
        }
        int topSize = top.getSize();
        boolean touchesTop = event.getRawSlots().stream().anyMatch(raw -> raw < topSize);
        if (touchesTop) {
            event.setCancelled(true);
        }
    }

    private static boolean movesIntoTop(InventoryClickEvent event) {
        return switch (event.getAction()) {
            case MOVE_TO_OTHER_INVENTORY, COLLECT_TO_CURSOR -> true;
            default -> false;
        };
    }

    private static @Nullable KitPreviewHolder holderOf(Inventory inventory) {
        InventoryHolder holder = inventory.getHolder();
        return holder instanceof KitPreviewHolder preview ? preview : null;
    }
}
