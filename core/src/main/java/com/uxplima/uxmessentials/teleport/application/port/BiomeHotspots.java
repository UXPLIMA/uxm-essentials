package com.uxplima.uxmessentials.teleport.application.port;

import java.util.Optional;
import java.util.random.RandomGenerator;

import com.uxplima.uxmessentials.shared.domain.WorldRef;
import com.uxplima.uxmessentials.teleport.domain.BiomeName;
import com.uxplima.uxmessentials.teleport.domain.HotspotChunk;

public interface BiomeHotspots {

    void record(WorldRef world, BiomeName biome, int chunkX, int chunkZ);

    Optional<HotspotChunk> sample(WorldRef world, BiomeName biome, RandomGenerator random);

    BiomeHotspots NONE = new BiomeHotspots() {
        @Override
        public void record(WorldRef world, BiomeName biome, int chunkX, int chunkZ) {}

        @Override
        public Optional<HotspotChunk> sample(WorldRef world, BiomeName biome, RandomGenerator random) {
            return Optional.empty();
        }
    };
}
