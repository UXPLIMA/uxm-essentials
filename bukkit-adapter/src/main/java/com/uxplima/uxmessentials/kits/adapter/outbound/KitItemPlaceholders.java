package com.uxplima.uxmessentials.kits.adapter.outbound;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.uxmessentials.shared.adapter.outbound.papi.PlaceholderApiSupport;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class KitItemPlaceholders {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private KitItemPlaceholders() {}

    static UnaryOperator<String> bridgeFor(java.util.UUID recipient, boolean enabled) {
        if (enabled && PlaceholderApiSupport.isPresent()) {
            return PlaceholderApiSupport.markupBridge(recipient);
        }
        return UnaryOperator.identity();
    }

    static void apply(ItemStack stack, UnaryOperator<String> placeholders) {
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return;
        }
        boolean changed = rewriteName(meta, placeholders);
        changed |= rewriteLore(meta, placeholders);
        if (changed) {
            stack.setItemMeta(meta);
        }
    }

    private static boolean rewriteName(ItemMeta meta, UnaryOperator<String> placeholders) {
        Component name = meta.hasDisplayName() ? meta.displayName() : null;
        if (name == null) {
            return false;
        }
        meta.displayName(resolve(name, placeholders));
        return true;
    }

    private static boolean rewriteLore(ItemMeta meta, UnaryOperator<String> placeholders) {
        List<Component> lore = meta.hasLore() ? meta.lore() : null;
        if (lore == null || lore.isEmpty()) {
            return false;
        }
        List<Component> resolved = new ArrayList<>(lore.size());
        for (Component line : lore) {
            resolved.add(resolve(line, placeholders));
        }
        meta.lore(resolved);
        return true;
    }

    private static Component resolve(Component component, UnaryOperator<String> placeholders) {
        return MINI.deserialize(placeholders.apply(MINI.serialize(component)));
    }
}
