package com.uxplima.uxmessentials.homes.adapter.inbound.gui;

import java.util.List;
import java.util.Objects;

import org.bukkit.Material;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record IconSelectorLayout(
        int rows,
        List<Material> icons,
        Material navMaterial,
        Material resetMaterial,
        int resetSlot,
        int prevSlot,
        int backSlot,
        int nextSlot) {

    public IconSelectorLayout {
        if (rows < 1 || rows > 6) {
            throw new IllegalArgumentException("rows must be 1..6, was " + rows);
        }
        Objects.requireNonNull(icons, "icons");
        if (icons.isEmpty()) {
            throw new IllegalArgumentException("icons must not be empty");
        }
        icons = List.copyOf(icons);
        Objects.requireNonNull(navMaterial, "navMaterial");
        Objects.requireNonNull(resetMaterial, "resetMaterial");
    }

    public static IconSelectorLayout codeDefault() {
        return new IconSelectorLayout(
                6,
                List.of(
                        Material.RED_BED,
                        Material.BLUE_BED,
                        Material.GREEN_BED,
                        Material.YELLOW_BED,
                        Material.WHITE_BED,
                        Material.BLACK_BED,
                        Material.PURPLE_BED,
                        Material.ORANGE_BED,
                        Material.GRASS_BLOCK,
                        Material.DIRT,
                        Material.STONE,
                        Material.COBBLESTONE,
                        Material.OAK_LOG,
                        Material.OAK_PLANKS,
                        Material.BRICKS,
                        Material.BOOKSHELF,
                        Material.CRAFTING_TABLE,
                        Material.FURNACE,
                        Material.CHEST,
                        Material.ENDER_CHEST,
                        Material.ANVIL,
                        Material.BEACON,
                        Material.ENCHANTING_TABLE,
                        Material.TORCH,
                        Material.DIAMOND_BLOCK,
                        Material.GOLD_BLOCK,
                        Material.IRON_BLOCK,
                        Material.EMERALD_BLOCK,
                        Material.NETHERITE_BLOCK,
                        Material.LAPIS_BLOCK,
                        Material.DIAMOND_SWORD,
                        Material.DIAMOND_PICKAXE,
                        Material.BOW,
                        Material.SHIELD,
                        Material.COMPASS,
                        Material.CLOCK,
                        Material.MAP,
                        Material.LANTERN,
                        Material.OAK_SAPLING,
                        Material.WHEAT,
                        Material.CAMPFIRE,
                        Material.CAKE),
                Material.ARROW,
                Material.BARRIER,
                45,
                48,
                49,
                50);
    }
}
