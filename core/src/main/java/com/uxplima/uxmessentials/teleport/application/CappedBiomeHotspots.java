package com.uxplima.uxmessentials.teleport.application;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.random.RandomGenerator;

import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.application.port.BiomeHotspots;
import com.uxplima.uxmessentials.teleport.domain.BiomeName;
import com.uxplima.uxmessentials.teleport.domain.HotspotChunk;

public final class CappedBiomeHotspots implements BiomeHotspots {

    private final int maxPerBiome;
    private final ConcurrentHashMap<UUID, ConcurrentHashMap<BiomeName, BoundedChunks>> perWorld =
            new ConcurrentHashMap<>();

    public CappedBiomeHotspots(int maxPerBiome) {
        if (maxPerBiome < 1) {
            throw new IllegalArgumentException("maxPerBiome must be >= 1: " + maxPerBiome);
        }
        this.maxPerBiome = maxPerBiome;
    }

    @Override
    public void record(WorldRef world, BiomeName biome, int chunkX, int chunkZ) {
        java.util.Objects.requireNonNull(world, "world");
        java.util.Objects.requireNonNull(biome, "biome");
        perWorld.computeIfAbsent(world.uid(), id -> new ConcurrentHashMap<>())
                .computeIfAbsent(biome, b -> new BoundedChunks(maxPerBiome))
                .add(new HotspotChunk(chunkX, chunkZ));
    }

    @Override
    public Optional<HotspotChunk> sample(WorldRef world, BiomeName biome, RandomGenerator random) {
        java.util.Objects.requireNonNull(world, "world");
        java.util.Objects.requireNonNull(biome, "biome");
        java.util.Objects.requireNonNull(random, "random");
        ConcurrentHashMap<BiomeName, BoundedChunks> byBiome = perWorld.get(world.uid());
        if (byBiome == null) {
            return Optional.empty();
        }
        BoundedChunks chunks = byBiome.get(biome);
        return chunks == null ? Optional.empty() : chunks.sample(random);
    }

    private static final class BoundedChunks {

        private final int cap;
        private final List<HotspotChunk> order = new ArrayList<>();
        private final Set<HotspotChunk> present = new HashSet<>();

        BoundedChunks(int cap) {
            this.cap = cap;
        }

        synchronized void add(HotspotChunk chunk) {
            if (!present.add(chunk)) {
                return;
            }
            order.add(chunk);
            if (order.size() > cap) {
                present.remove(order.remove(0));
            }
        }

        synchronized Optional<HotspotChunk> sample(RandomGenerator random) {
            if (order.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(order.get(random.nextInt(order.size())));
        }
    }
}
