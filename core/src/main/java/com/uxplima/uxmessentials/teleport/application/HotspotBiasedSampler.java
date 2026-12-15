package com.uxplima.uxmessentials.teleport.application;

import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import com.uxplima.uxmessentials.teleport.application.port.BiomeHotspots;
import com.uxplima.uxmessentials.teleport.domain.BiomeName;
import com.uxplima.uxmessentials.teleport.domain.HotspotChunk;
import com.uxplima.uxmessentials.teleport.domain.SafeSearchArea;

public final class HotspotBiasedSampler {

    private final BiomeHotspots hotspots;
    private final double hotspotWeight;
    private final int hotspotRadius;

    public HotspotBiasedSampler(BiomeHotspots hotspots, double hotspotWeight, int hotspotRadius) {
        this.hotspots = Objects.requireNonNull(hotspots, "hotspots");
        if (hotspotWeight < 0.0 || hotspotWeight > 1.0) {
            throw new IllegalArgumentException("hotspotWeight must be within [0, 1]: " + hotspotWeight);
        }
        if (hotspotRadius < 1) {
            throw new IllegalArgumentException("hotspotRadius must be >= 1: " + hotspotRadius);
        }
        this.hotspotWeight = hotspotWeight;
        this.hotspotRadius = hotspotRadius;
    }

    public double[] sample(SafeSearchArea area, RandomGenerator random) {
        Objects.requireNonNull(area, "area");
        Objects.requireNonNull(random, "random");
        Optional<BiomeName> target = area.targetBiomeName();
        if (target.isPresent() && hotspotWeight > 0.0 && random.nextDouble() < hotspotWeight) {
            Optional<double[]> nearHotspot = sampleNearHotspot(area, target.get(), random);
            if (nearHotspot.isPresent()) {
                return nearHotspot.get();
            }
        }
        return uniform(area, random);
    }

    private Optional<double[]> sampleNearHotspot(SafeSearchArea area, BiomeName biome, RandomGenerator random) {
        Optional<HotspotChunk> hotspot = hotspots.sample(area.world(), biome, random);
        if (hotspot.isEmpty()) {
            return Optional.empty();
        }
        HotspotChunk chunk = hotspot.get();
        double offset = random.nextDouble() * hotspotRadius;
        double angle = random.nextDouble(0, 2 * Math.PI);
        double x = chunk.centerBlockX() + (offset * Math.cos(angle));
        double z = chunk.centerBlockZ() + (offset * Math.sin(angle));
        return area.contains(x, z) ? Optional.of(new double[] {x, z}) : Optional.empty();
    }

    private static double[] uniform(SafeSearchArea area, RandomGenerator random) {
        double min = area.minRadius();
        double max = area.maxRadius();
        double angle = random.nextDouble(0, 2 * Math.PI);
        double minSq = min * min;
        double maxSq = max * max;
        double radius = maxSq <= minSq ? min : Math.sqrt(random.nextDouble(minSq, maxSq));
        double x = area.centerX() + (radius * Math.cos(angle));
        double z = area.centerZ() + (radius * Math.sin(angle));
        return new double[] {x, z};
    }
}
