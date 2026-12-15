package com.uxplima.uxmessentials.teleport.adapter.outbound;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.block.Biome;

import com.uxplima.uxmessentials.teleport.application.port.BiomeCatalog;
import com.uxplima.uxmessentials.teleport.domain.BiomeName;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

@NullMarked
public final class BukkitBiomeCatalog implements BiomeCatalog {

    @Override
    public Optional<BiomeName> resolve(String rawKey) {
        Objects.requireNonNull(rawKey, "rawKey");
        String trimmed = rawKey.trim().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty()) {
            return Optional.empty();
        }
        NamespacedKey key = NamespacedKey.fromString(trimmed);
        Biome biome = key == null ? null : lookup(key);
        return biome == null
                ? Optional.empty()
                : Optional.of(BiomeName.of(biome.getKey().getKey()));
    }

    @Override
    public List<String> keys() {
        return biomes().map(biome -> biome.getKey().getKey()).sorted().toList();
    }

    @SuppressWarnings("deprecation")
    private static @Nullable Biome lookup(NamespacedKey key) {
        return Registry.BIOME.get(key);
    }

    @SuppressWarnings("deprecation")
    private static java.util.stream.Stream<Biome> biomes() {
        return Registry.BIOME.stream();
    }
}
