package com.uxplima.uxmessentials.survival.adapter.inbound.listener;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import org.jspecify.annotations.NullMarked;

@NullMarked
final class SurvivalHeads {

    private SurvivalHeads() {}

    private static final Map<EntityType, Material> MOB_HEADS = mobHeads();

    static ItemStack playerHead(Player victim) {
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (head.getItemMeta() instanceof SkullMeta meta) {
            meta.setOwningPlayer(victim);
            head.setItemMeta(meta);
        }
        return head;
    }

    static Optional<Material> mobHeadMaterial(EntityType type) {
        return Optional.ofNullable(MOB_HEADS.get(type));
    }

    static ItemStack mobHead(Material headMaterial) {
        return new ItemStack(headMaterial);
    }

    private static Map<EntityType, Material> mobHeads() {
        Map<EntityType, Material> heads = new EnumMap<>(EntityType.class);
        heads.put(EntityType.ZOMBIE, Material.ZOMBIE_HEAD);
        heads.put(EntityType.SKELETON, Material.SKELETON_SKULL);
        heads.put(EntityType.WITHER_SKELETON, Material.WITHER_SKELETON_SKULL);
        heads.put(EntityType.CREEPER, Material.CREEPER_HEAD);
        heads.put(EntityType.PIGLIN, Material.PIGLIN_HEAD);
        heads.put(EntityType.ENDER_DRAGON, Material.DRAGON_HEAD);
        return heads;
    }
}
