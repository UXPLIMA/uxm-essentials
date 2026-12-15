package com.uxplima.uxmessentials.kits.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import net.kyori.adventure.text.Component;

import com.uxplima.uxmessentials.kits.adapter.outbound.KitItemCodec;
import com.uxplima.uxmessentials.kits.domain.KitItem;
import com.uxplima.uxmlib.item.ItemBuilder;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class KitGuiLayout {

    static final int SLOTS_PER_ROW = 9;
    static final int MAX_ROWS = 6;
    static final int MAX_SLOTS = MAX_ROWS * SLOTS_PER_ROW;

    private KitGuiLayout() {}

    static int rowsFor(int itemCount) {
        if (itemCount <= 0) {
            return 1;
        }
        int rows = (itemCount + SLOTS_PER_ROW - 1) / SLOTS_PER_ROW;
        return Math.min(rows, MAX_ROWS);
    }

    static void seed(Inventory menu, List<KitItem> items, Material fillerMaterial) {
        Objects.requireNonNull(menu, "menu");
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(fillerMaterial, "fillerMaterial");
        int size = menu.getSize();
        ItemStack pane = ItemBuilder.of(fillerMaterial).name(Component.empty()).build();
        for (int slot = 0; slot < size; slot++) {
            menu.setItem(slot, pane.clone());
        }
        int fallbackSlot = 0;
        for (KitItem item : items) {
            ItemStack decoded = KitItemCodec.decode(item);
            if (item.slot().isPresent()) {
                int targetSlot = item.slot().get();
                if (targetSlot >= 0 && targetSlot < size) {
                    menu.setItem(targetSlot, decoded);
                }
            } else {
                while (fallbackSlot < size) {
                    ItemStack current = menu.getItem(fallbackSlot);
                    if (current != null && current.getType() == fillerMaterial) {
                        break;
                    }
                    fallbackSlot++;
                }
                if (fallbackSlot < size) {
                    menu.setItem(fallbackSlot, decoded);
                    fallbackSlot++;
                }
            }
        }
    }

    static void seedEditable(Inventory menu, List<KitItem> items) {
        Objects.requireNonNull(menu, "menu");
        Objects.requireNonNull(items, "items");
        int size = menu.getSize();
        for (int slot = 0; slot < size; slot++) {
            menu.setItem(slot, null);
        }
        int fallbackSlot = 0;
        for (KitItem item : items) {
            ItemStack decoded = KitItemCodec.decode(item);
            if (item.slot().isPresent()) {
                int targetSlot = item.slot().get();
                if (targetSlot >= 0 && targetSlot < size) {
                    menu.setItem(targetSlot, decoded);
                }
            } else {
                while (fallbackSlot < size && menu.getItem(fallbackSlot) != null) {
                    fallbackSlot++;
                }
                if (fallbackSlot < size) {
                    menu.setItem(fallbackSlot, decoded);
                    fallbackSlot++;
                }
            }
        }
    }

    static List<KitItem> encode(Inventory menu) {
        Objects.requireNonNull(menu, "menu");
        return KitItemCodec.encodeAll(menu.getContents());
    }
}
