package com.uxplima.uxmessentials.kits.adapter.outbound;

import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;

import org.bukkit.inventory.ItemStack;

import com.uxplima.uxmessentials.kits.domain.KitItem;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class KitItemCodec {

    private KitItemCodec() {}

    public static List<KitItem> encodeAll(ItemStack[] contents) {
        Objects.requireNonNull(contents, "contents");
        List<KitItem> items = new ArrayList<>();
        for (int i = 0; i < contents.length; i++) {
            ItemStack stack = contents[i];
            if (stack != null && !stack.getType().isAir()) {
                if (i >= 0 && i <= 40) {
                    items.add(encode(stack, i));
                } else {
                    items.add(encode(stack));
                }
            }
        }
        return List.copyOf(items);
    }

    public static KitItem encode(ItemStack stack) {
        Objects.requireNonNull(stack, "stack");
        String data = Base64.getEncoder().encodeToString(stack.serializeAsBytes());
        return KitItem.of(data, stack.getAmount());
    }

    public static KitItem encode(ItemStack stack, int slot) {
        Objects.requireNonNull(stack, "stack");
        String data = Base64.getEncoder().encodeToString(stack.serializeAsBytes());
        return KitItem.of(data, stack.getAmount(), java.util.Optional.of(slot));
    }

    public static ItemStack decode(KitItem item) {
        Objects.requireNonNull(item, "item");
        try {
            byte[] bytes = Base64.getDecoder().decode(item.data());
            return ItemStack.deserializeBytes(bytes);
        } catch (RuntimeException malformed) {
            throw new IllegalArgumentException("kit item payload could not be decoded", malformed);
        }
    }
}
