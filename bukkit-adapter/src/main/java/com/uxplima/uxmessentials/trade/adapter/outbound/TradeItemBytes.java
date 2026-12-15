package com.uxplima.uxmessentials.trade.adapter.outbound;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import org.bukkit.inventory.ItemStack;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class TradeItemBytes {

    private TradeItemBytes() {}

    public static String encode(List<ItemStack> items) {
        if (items.isEmpty()) {
            return "";
        }
        byte[] bytes = ItemStack.serializeItemsAsBytes(items.toArray(ItemStack[]::new));
        return Base64.getEncoder().encodeToString(bytes);
    }

    public static List<ItemStack> decode(@Nullable String itemData) {
        List<ItemStack> stacks = new ArrayList<>();
        if (itemData == null || itemData.isBlank()) {
            return stacks;
        }
        try {
            for (@Nullable ItemStack stack :
                    ItemStack.deserializeItemsFromBytes(Base64.getDecoder().decode(itemData))) {
                if (stack != null && !stack.getType().isAir()) {
                    stacks.add(stack);
                }
            }
        } catch (RuntimeException corrupt) {
            return new ArrayList<>();
        }
        return stacks;
    }

    public static int totalCount(List<ItemStack> items) {
        int total = 0;
        for (ItemStack stack : items) {
            total += stack.getAmount();
        }
        return total;
    }
}
