package com.uxplima.uxmessentials.worlds.application;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.worlds.domain.BiomeId;
import com.uxplima.uxmessentials.worlds.domain.FlatLayerPlan;
import com.uxplima.uxmessentials.worlds.domain.WorldDefaults;
import com.uxplima.uxmessentials.worlds.domain.WorldEnvironment;
import com.uxplima.uxmessentials.worlds.domain.WorldGenType;
import com.uxplima.uxmessentials.worlds.domain.WorldProperties;
import com.uxplima.uxmessentials.worlds.domain.WorldProperty;
import com.uxplima.uxmessentials.worlds.domain.WorldSettings;

public final class WorldsSettings {

    private static final Duration DEFAULT_DELETE_CONFIRM_TIMEOUT = Duration.ofSeconds(30);
    private static final String SETTINGS_DEFAULTS = "settings.defaults.";

    private final ConfigStore config;

    public WorldsSettings(ConfigStore config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public boolean protectDefaultWorld() {
        return config.getBoolean("protect-default-world", true);
    }

    public boolean autoAdoptLoaded() {
        return config.getBoolean("auto-adopt-loaded", true);
    }

    public boolean autoLoadRegistered() {
        return config.getBoolean("auto-load-registered", true);
    }

    public Duration deleteConfirmTimeout() {
        return WorldsDuration.parse(config.getString("delete-confirm-timeout", "30s"))
                .filter(timeout -> !timeout.isZero())
                .orElse(DEFAULT_DELETE_CONFIRM_TIMEOUT);
    }

    public WorldDefaults creationDefaults() {
        WorldDefaults vanilla = WorldDefaults.vanilla();
        WorldSettings settings = WorldSettings.defaults()
                .with(WorldProperties.PVP, settingFlag(WorldProperties.PVP))
                .with(WorldProperties.DIFFICULTY, settingValue(WorldProperties.DIFFICULTY))
                .with(WorldProperties.FORCE_GAMEMODE, settingValue(WorldProperties.FORCE_GAMEMODE))
                .with(WorldProperties.SPAWN_ANIMALS, settingFlag(WorldProperties.SPAWN_ANIMALS))
                .with(WorldProperties.SPAWN_MONSTERS, settingFlag(WorldProperties.SPAWN_MONSTERS));
        return new WorldDefaults(
                WorldEnvironment.parse(config.getString("defaults.environment", ""))
                        .orElse(vanilla.environment()),
                WorldGenType.parse(config.getString("defaults.world-type", "")).orElse(vanilla.worldType()),
                config.getBoolean("defaults.generate-structures", vanilla.generateStructures()),
                settings);
    }

    private boolean settingFlag(WorldProperty<Boolean> property) {
        return config.getBoolean(SETTINGS_DEFAULTS + property.key(), property.defaultValue());
    }

    private <T> T settingValue(WorldProperty<T> property) {
        String raw = config.getString(SETTINGS_DEFAULTS + property.key(), property.encode(property.defaultValue()));
        return property.decode(raw).orElse(property.defaultValue());
    }

    public FlatLayerPlan flatLayers() {
        return FlatLayerPlan.parse(config.getStringList("generators.flat.layers", List.of()));
    }

    public BiomeId voidBiome() {
        return BiomeId.of(config.getString("generators.void.biome", "plains"));
    }

    public BiomeId flatBiome() {
        return BiomeId.of(config.getString("generators.flat.biome", "plains"));
    }

    public boolean redirectOnRestrictedJoin() {
        return config.getBoolean("access.redirect-on-restricted-join", true);
    }

    public int pregenMaxRadius() {
        return Math.max(1, config.getInt("pregen.max-radius", 200));
    }

    public int pregenMaxConcurrent() {
        return Math.max(1, config.getInt("pregen.max-concurrent-chunks", 10));
    }

    public java.time.Duration pregenTickPeriod() {
        return java.time.Duration.ofMillis(50L * Math.max(1, config.getInt("pregen.tick-period-ticks", 1)));
    }

    public String backupDirectory() {
        return config.getString("backup.directory", "backups/worlds");
    }

    public int backupRetentionCount() {
        return Math.max(1, config.getInt("backup.retention-count", 10));
    }

    public boolean autoUnloadEnabled() {
        return config.getBoolean("auto-unload.enabled", false);
    }

    public java.time.Duration autoUnloadIdle() {
        return java.time.Duration.ofMinutes(Math.max(0, config.getInt("auto-unload.idle-minutes", 30)));
    }

    public java.time.Duration autoUnloadSweepInterval() {
        return java.time.Duration.ofSeconds(Math.max(1, config.getInt("auto-unload.sweep-interval-seconds", 60)));
    }

    public java.util.Set<String> autoUnloadExcluded() {
        return java.util.Set.copyOf(config.getStringList("auto-unload.excluded-worlds", java.util.List.of()));
    }
}
