package com.uxplima.uxmessentials.npc.adapter.outbound;

import java.util.Base64;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class EquipmentPayloads {

    private static final String SERIALIZED_PREFIX = "b64:";

    private EquipmentPayloads() {}

    public static String serialize(ItemStack item) {
        Objects.requireNonNull(item, "item");
        return SERIALIZED_PREFIX + Base64.getEncoder().encodeToString(item.serializeAsBytes());
    }

    public static boolean isSerialized(@Nullable String token) {
        return token != null && token.startsWith(SERIALIZED_PREFIX);
    }

    public static Optional<ItemStack> resolve(@Nullable String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        if (isSerialized(token)) {
            return deserialize(token.substring(SERIALIZED_PREFIX.length()));
        }
        return fromMaterialName(token);
    }

    private static Optional<ItemStack> deserialize(String base64) {
        try {
            byte[] bytes = Base64.getDecoder().decode(base64);
            return Optional.of(ItemStack.deserializeBytes(bytes));
        } catch (RuntimeException bad) {
            return Optional.empty();
        }
    }

    private static Optional<ItemStack> fromMaterialName(String name) {
        Material material = Material.matchMaterial(name.strip().toUpperCase(Locale.ROOT));
        if (material == null || material.isAir() || !material.isItem()) {
            return Optional.empty();
        }
        return Optional.of(new ItemStack(material));
    }
}
