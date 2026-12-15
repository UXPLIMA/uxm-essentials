package com.uxplima.uxmessentials.npc.adapter.inbound.gui;

import java.util.Locale;
import java.util.Objects;

import org.bukkit.Material;
import org.bukkit.entity.EntityType;

final class NpcTypeIcon {

    private static final String SPAWN_EGG_SUFFIX = "_SPAWN_EGG";

    private NpcTypeIcon() {}

    static Material iconFor(EntityType type) {
        Objects.requireNonNull(type, "type");
        if (type == EntityType.PLAYER) {
            return Material.PLAYER_HEAD;
        }
        Material egg = Material.getMaterial(type.name() + SPAWN_EGG_SUFFIX);
        return egg != null ? egg : Material.EGG;
    }

    static Material iconFor(String entityTypeName) {
        Objects.requireNonNull(entityTypeName, "entityTypeName");
        try {
            return iconFor(EntityType.valueOf(entityTypeName.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Material.PLAYER_HEAD;
        }
    }
}
