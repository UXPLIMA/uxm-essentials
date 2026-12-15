package com.uxplima.uxmessentials.itemworld.adapter;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

import com.uxplima.uxmlib.item.ItemBuilder;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class ItemEdits {

    private static final MiniMessage MINI = MiniMessage.miniMessage();

    private ItemEdits() {}

    public static ItemStack rename(ItemStack item, String miniMessageName) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(miniMessageName, "miniMessageName");
        return ItemBuilder.from(item).name(MINI.deserialize(miniMessageName)).build();
    }

    public static ItemStack resetName(ItemStack item) {
        Objects.requireNonNull(item, "item");
        return ItemBuilder.from(item).clearName().build();
    }

    public static List<String> currentLore(ItemStack item) {
        Objects.requireNonNull(item, "item");
        ItemMeta meta = item.getItemMeta();
        @Nullable List<Component> lore = meta == null ? null : meta.lore();
        if (lore == null) {
            return List.of();
        }
        List<String> out = new ArrayList<>(lore.size());
        for (Component line : lore) {
            out.add(MINI.serialize(line));
        }
        return out;
    }

    public static ItemStack withLore(ItemStack item, List<String> lines) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(lines, "lines");
        ItemBuilder builder = ItemBuilder.from(item);
        if (lines.isEmpty()) {
            return builder.clearLore().build();
        }
        List<Component> components = new ArrayList<>(lines.size());
        for (String line : lines) {
            components.add(MINI.deserialize(line));
        }
        return builder.lore(components).build();
    }

    public static ItemStack enchant(ItemStack item, Enchantment enchant, int level) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(enchant, "enchant");
        return ItemBuilder.from(item).enchant(enchant, level).build();
    }

    public static ItemStack removeEnchant(ItemStack item, Enchantment enchant) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(enchant, "enchant");
        return ItemBuilder.from(item).removeEnchant(enchant).build();
    }

    public static ItemStack setFlag(ItemStack item, ItemFlag flag, boolean on) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(flag, "flag");
        ItemBuilder builder = ItemBuilder.from(item);
        return (on ? builder.flags(flag) : builder.removeFlags(flag)).build();
    }

    public static ItemStack unbreakable(ItemStack item, boolean on) {
        Objects.requireNonNull(item, "item");
        return ItemBuilder.from(item).unbreakable(on).build();
    }

    public static ItemStack customModelData(ItemStack item, OptionalInt id) {
        Objects.requireNonNull(item, "item");
        Objects.requireNonNull(id, "id");
        List<Float> floats = id.isPresent() ? List.of((float) id.getAsInt()) : List.of();
        return ItemBuilder.from(item).customModelDataFloats(floats).build();
    }

    public static ItemStack damage(ItemStack item, int value) {
        Objects.requireNonNull(item, "item");
        return ItemBuilder.from(item).damage(value).build();
    }
}
