package com.uxplima.uxmessentials.teleport.domain;

import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.WorldRef;
import org.jspecify.annotations.Nullable;

public record SafeSearchArea(
        WorldRef world,
        double centerX,
        double centerZ,
        double minRadius,
        double configuredMaxRadius,
        double borderRadius,
        @Nullable BiomeName targetBiome) {

    public SafeSearchArea {
        Objects.requireNonNull(world, "world");
        requireFinite(centerX, "centerX");
        requireFinite(centerZ, "centerZ");
        if (minRadius < 0) {
            throw new IllegalArgumentException("minRadius must be >= 0: " + minRadius);
        }
        if (configuredMaxRadius < minRadius) {
            throw new IllegalArgumentException("configuredMaxRadius must be >= minRadius");
        }
        if (borderRadius < 0) {
            throw new IllegalArgumentException("borderRadius must be >= 0: " + borderRadius);
        }
    }

    public SafeSearchArea(
            WorldRef world,
            double centerX,
            double centerZ,
            double minRadius,
            double configuredMaxRadius,
            double borderRadius) {
        this(world, centerX, centerZ, minRadius, configuredMaxRadius, borderRadius, null);
    }

    public SafeSearchArea withTargetBiome(BiomeName biome) {
        Objects.requireNonNull(biome, "biome");
        return new SafeSearchArea(world, centerX, centerZ, minRadius, configuredMaxRadius, borderRadius, biome);
    }

    public SafeSearchArea withConfiguredMaxRadius(double newConfiguredMaxRadius) {
        double clamped = Math.max(minRadius, newConfiguredMaxRadius);
        return new SafeSearchArea(world, centerX, centerZ, minRadius, clamped, borderRadius, targetBiome);
    }

    public Optional<BiomeName> targetBiomeName() {
        return Optional.ofNullable(targetBiome);
    }

    public double maxRadius() {
        return Math.min(configuredMaxRadius, borderRadius);
    }

    public boolean contains(double x, double z) {
        double r = radiusOf(x, z);
        return r >= minRadius && r <= maxRadius();
    }

    public double radiusOf(double x, double z) {
        double dx = x - centerX;
        double dz = z - centerZ;
        return Math.sqrt((dx * dx) + (dz * dz));
    }

    private static void requireFinite(double value, String field) {
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(field + " must be finite: " + value);
        }
    }
}
