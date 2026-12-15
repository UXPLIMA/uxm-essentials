package com.uxplima.uxmessentials.itemworld.adapter.outbound;

import java.util.Locale;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemFlag;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;

import com.uxplima.uxmessentials.itemworld.domain.AttributeSpec;
import com.uxplima.uxmessentials.itemworld.domain.EnchantSpec;
import com.uxplima.uxmessentials.itemworld.domain.ItemQuery;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitItemResolver {

    private BukkitItemResolver() {}

    public static Optional<Material> material(ItemQuery query) {
        NamespacedKey key = NamespacedKey.fromString(query.asKey());
        if (key == null) {
            return Optional.empty();
        }
        Material material = Registry.MATERIAL.get(key);
        if (material == null || !material.isItem()) {
            return Optional.empty();
        }
        return Optional.of(material);
    }

    public static Optional<Enchantment> enchantment(EnchantSpec spec) {
        NamespacedKey key = NamespacedKey.fromString(spec.enchantId());
        if (key == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.ENCHANTMENT)
                .get(key));
    }

    public static Optional<ItemFlag> itemFlag(String token) {
        String normalised = token.trim().toUpperCase(Locale.ROOT);
        try {
            return Optional.of(ItemFlag.valueOf(normalised));
        } catch (IllegalArgumentException unknownFlag) {
            return Optional.empty();
        }
    }

    public static Optional<Enchantment> enchantmentByToken(String rawId) {
        NamespacedKey key = NamespacedKey.fromString(rawId.trim().toLowerCase(Locale.ROOT));
        if (key == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(RegistryAccess.registryAccess()
                .getRegistry(RegistryKey.ENCHANTMENT)
                .get(key));
    }

    public static Optional<Attribute> attribute(AttributeSpec spec) {
        NamespacedKey key = NamespacedKey.fromString(spec.attributeId());
        if (key == null) {
            return Optional.empty();
        }
        try {
            return Optional.ofNullable(RegistryAccess.registryAccess()
                    .getRegistry(RegistryKey.ATTRIBUTE)
                    .get(key));
        } catch (RuntimeException registryUnavailable) {
            return Optional.empty();
        }
    }

    public static Optional<EquipmentSlotGroup> slotGroup(String token) {
        return switch (token.trim().toLowerCase(Locale.ROOT)) {
            case "", "any" -> Optional.of(EquipmentSlotGroup.ANY);
            case "hand", "mainhand", "main_hand" -> Optional.of(EquipmentSlotGroup.MAINHAND);
            case "off_hand", "offhand" -> Optional.of(EquipmentSlotGroup.OFFHAND);
            case "feet" -> Optional.of(EquipmentSlotGroup.FEET);
            case "legs" -> Optional.of(EquipmentSlotGroup.LEGS);
            case "chest" -> Optional.of(EquipmentSlotGroup.CHEST);
            case "head" -> Optional.of(EquipmentSlotGroup.HEAD);
            case "armor" -> Optional.of(EquipmentSlotGroup.ARMOR);
            case "body" -> Optional.of(EquipmentSlotGroup.BODY);
            default -> Optional.empty();
        };
    }
}
