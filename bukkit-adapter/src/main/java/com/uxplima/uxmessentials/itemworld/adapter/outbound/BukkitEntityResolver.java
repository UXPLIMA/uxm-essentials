package com.uxplima.uxmessentials.itemworld.adapter.outbound;

import java.util.Optional;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.EntityType;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class BukkitEntityResolver {

    private BukkitEntityResolver() {}

    public static Optional<EntityType> spawnable(String typeId) {
        NamespacedKey key = NamespacedKey.fromString(typeId);
        if (key == null) {
            return Optional.empty();
        }
        EntityType type = Registry.ENTITY_TYPE.get(key);
        if (type == null || type == EntityType.UNKNOWN || type == EntityType.PLAYER || !type.isSpawnable()) {
            return Optional.empty();
        }
        return Optional.of(type);
    }
}
