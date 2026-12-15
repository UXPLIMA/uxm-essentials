package com.uxplima.uxmessentials.poses.application;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public record PosesConfig(
        boolean enabled,
        Features features,
        boolean sitOnBlocks,
        List<String> sittableMaterials,
        double maxDistance,
        boolean returnToStart,
        boolean snore,
        boolean respectClaims,
        boolean respectWorldguard) {

    private static final List<String> DEFAULT_SITTABLE = List.of("*_STAIRS", "*_SLAB", "*_CARPET");

    private static final double DEFAULT_MAX_DISTANCE = 2.0;

    public PosesConfig {
        Objects.requireNonNull(features, "features");
        Objects.requireNonNull(sittableMaterials, "sittableMaterials");
        sittableMaterials = List.copyOf(sittableMaterials);
        if (!Double.isFinite(maxDistance) || maxDistance <= 0) {
            throw new IllegalArgumentException("max-distance must be a positive, finite number: " + maxDistance);
        }
    }

    public static PosesConfig from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        return new PosesConfig(
                config.getBoolean("enabled", true),
                Features.from(config),
                config.getBoolean("sit-on-blocks", true),
                config.getStringList("sittable-materials", DEFAULT_SITTABLE),
                config.getDouble("max-distance", DEFAULT_MAX_DISTANCE),
                config.getBoolean("return-to-start", true),
                config.getBoolean("snore", true),
                config.getBoolean("respect-claims", true),
                config.getBoolean("respect-worldguard", true));
    }

    public record Features(
            boolean sit, boolean playerSit, boolean lay, boolean bellyflop, boolean spin, boolean crawl) {

        public static Features from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            return new Features(
                    config.getBoolean("features.sit", true),
                    config.getBoolean("features.player-sit", false),
                    config.getBoolean("features.lay", true),
                    config.getBoolean("features.bellyflop", true),
                    config.getBoolean("features.spin", true),
                    config.getBoolean("features.crawl", true));
        }
    }
}
