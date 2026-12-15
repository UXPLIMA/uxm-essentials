package com.uxplima.uxmessentials.worlds.adapter.outbound;

import java.util.List;
import java.util.Objects;
import java.util.Random;

import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.worlds.domain.FlatLayer;
import com.uxplima.uxmessentials.worlds.domain.FlatLayerPlan;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class FlatChunkGenerator extends ChunkGenerator {

    record ResolvedLayer(BlockData block, int height) {
        ResolvedLayer {
            Objects.requireNonNull(block, "block");
            if (height < 1) {
                throw new IllegalArgumentException("resolved layer height must be at least 1: " + height);
            }
        }
    }

    private final List<ResolvedLayer> plan;
    private final BiomeProvider biomeProvider;

    FlatChunkGenerator(List<ResolvedLayer> plan, BiomeProvider biomeProvider) {
        this.plan = List.copyOf(Objects.requireNonNull(plan, "plan"));
        this.biomeProvider = Objects.requireNonNull(biomeProvider, "biomeProvider");
    }

    static FlatChunkGenerator from(FlatLayerPlan plan, BiomeProvider biomeProvider, Logger log) {
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(biomeProvider, "biomeProvider");
        Objects.requireNonNull(log, "log");
        List<ResolvedLayer> resolved = plan.layers().stream()
                .map(layer -> new ResolvedLayer(blockData(layer, log), layer.height()))
                .toList();
        return new FlatChunkGenerator(resolved, biomeProvider);
    }

    private static BlockData blockData(FlatLayer layer, Logger log) {
        Material material = Material.matchMaterial(layer.block().namespacedValue());
        if (material == null) {
            log.warn("unknown block {}, using stone", layer.block().value());
            material = Material.STONE;
        }
        return material.createBlockData();
    }

    List<ResolvedLayer> resolvedPlan() {
        return plan;
    }

    @Override
    public void generateNoise(WorldInfo worldInfo, Random random, int chunkX, int chunkZ, ChunkData data) {
        int top = data.getMaxHeight();
        int y = data.getMinHeight();
        for (ResolvedLayer layer : plan) {
            if (y >= top) {
                return;
            }
            int bandTop = Math.min(y + layer.height(), top);
            data.setRegion(0, y, 0, 16, bandTop, 16, layer.block());
            y = bandTop;
        }
    }

    @Override
    public boolean shouldGenerateNoise() {
        return false;
    }

    @Override
    public boolean shouldGenerateSurface() {
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean shouldGenerateBedrock() {
        return false;
    }

    @Override
    public boolean shouldGenerateCaves() {
        return false;
    }

    @Override
    public boolean shouldGenerateDecorations() {
        return false;
    }

    @Override
    public boolean shouldGenerateMobs() {
        return false;
    }

    @Override
    public boolean shouldGenerateStructures() {
        return false;
    }

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo worldInfo) {
        return biomeProvider;
    }
}
