package com.uxplima.uxmessentials.holograms.adapter.outbound;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
final class HologramModels {

    private HologramModels() {}

    static @Nullable ItemStack itemOf(@Nullable String materialName) {
        if (materialName == null || materialName.isBlank()) {
            return null;
        }
        Material material = Material.matchMaterial(materialName.strip().toUpperCase(Locale.ROOT));
        if (material == null || !material.isItem()) {
            return null;
        }
        return new ItemStack(material);
    }

    static @Nullable BlockData blockOf(@Nullable String blockData) {
        if (blockData == null || blockData.isBlank()) {
            return null;
        }
        try {
            return Bukkit.createBlockData(blockData.strip());
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }

    static @Nullable ItemStack headOf(@Nullable String texture) {
        if (texture == null || texture.isBlank()) {
            return null;
        }
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        if (!(head.getItemMeta() instanceof SkullMeta skull)) {
            return null;
        }
        PlayerProfile profile = Bukkit.createProfile(UUID.nameUUIDFromBytes(texture.getBytes(StandardCharsets.UTF_8)));
        profile.setProperty(new ProfileProperty("textures", texture));
        skull.setPlayerProfile(profile);
        head.setItemMeta(skull);
        return head;
    }

    static org.bukkit.entity.@Nullable EntityType entityTypeOf(@Nullable String entityType) {
        if (entityType == null || entityType.isBlank()) {
            return null;
        }
        org.bukkit.entity.EntityType type;
        try {
            type = org.bukkit.entity.EntityType.valueOf(entityType.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return null;
        }
        Class<?> entityClass = type.getEntityClass();
        boolean living = entityClass != null && org.bukkit.entity.LivingEntity.class.isAssignableFrom(entityClass);
        return type.isSpawnable() && living ? type : null;
    }
}
