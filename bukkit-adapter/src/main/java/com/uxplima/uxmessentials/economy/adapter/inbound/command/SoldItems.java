package com.uxplima.uxmessentials.economy.adapter.inbound.command;

import java.util.Map;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import org.jspecify.annotations.NullMarked;

@NullMarked
final class SoldItems {

    private SoldItems() {}

    static int take(Player player, Material material, int amount) {
        Map<Integer, ItemStack> missing = player.getInventory().removeItem(new ItemStack(material, amount));
        return amount - missing.values().stream().mapToInt(ItemStack::getAmount).sum();
    }
}
