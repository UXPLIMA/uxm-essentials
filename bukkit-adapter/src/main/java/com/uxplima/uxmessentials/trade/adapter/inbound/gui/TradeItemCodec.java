package com.uxplima.uxmessentials.trade.adapter.inbound.gui;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.trade.domain.OfferedItem;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class TradeItemCodec {

    private TradeItemCodec() {}

    static List<OfferedItem> items(@Nullable ItemStack @Nullable [] offer) {
        List<OfferedItem> items = new ArrayList<>();
        if (offer == null) {
            return items;
        }
        for (@Nullable ItemStack stack : offer) {
            if (stack != null && !stack.getType().isAir()) {
                items.add(new OfferedItem(stack.getType().name(), stack.getAmount()));
            }
        }
        return items;
    }

    static List<ItemStack> stacks(@Nullable ItemStack @Nullable [] offer) {
        List<ItemStack> stacks = new ArrayList<>();
        if (offer == null) {
            return stacks;
        }
        for (@Nullable ItemStack stack : offer) {
            if (stack != null && !stack.getType().isAir()) {
                stacks.add(stack.clone());
            }
        }
        return stacks;
    }
}
