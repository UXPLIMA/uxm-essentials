package com.uxplima.uxmessentials.survival.adapter.inbound.listener;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.bukkit.Material;

import org.jspecify.annotations.NullMarked;

@NullMarked
final class Saplings {

    private static final Map<Material, Material> LOG_TO_SAPLING = Map.ofEntries(
            Map.entry(Material.OAK_LOG, Material.OAK_SAPLING),
            Map.entry(Material.SPRUCE_LOG, Material.SPRUCE_SAPLING),
            Map.entry(Material.BIRCH_LOG, Material.BIRCH_SAPLING),
            Map.entry(Material.JUNGLE_LOG, Material.JUNGLE_SAPLING),
            Map.entry(Material.ACACIA_LOG, Material.ACACIA_SAPLING),
            Map.entry(Material.DARK_OAK_LOG, Material.DARK_OAK_SAPLING),
            Map.entry(Material.CHERRY_LOG, Material.CHERRY_SAPLING),
            Map.entry(Material.PALE_OAK_LOG, Material.PALE_OAK_SAPLING),
            Map.entry(Material.MANGROVE_LOG, Material.MANGROVE_PROPAGULE));

    private static final Set<Material> SOILS = Set.of(
            Material.DIRT,
            Material.GRASS_BLOCK,
            Material.PODZOL,
            Material.COARSE_DIRT,
            Material.ROOTED_DIRT,
            Material.MOSS_BLOCK,
            Material.MYCELIUM,
            Material.MUD,
            Material.MUDDY_MANGROVE_ROOTS);

    private Saplings() {}

    static Optional<Material> forLog(Material log) {
        return Optional.ofNullable(LOG_TO_SAPLING.get(log));
    }

    static boolean isSoil(Material ground) {
        return SOILS.contains(ground);
    }
}
