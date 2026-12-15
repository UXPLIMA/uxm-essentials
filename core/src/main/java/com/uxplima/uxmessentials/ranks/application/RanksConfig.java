package com.uxplima.uxmessentials.ranks.application;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public record RanksConfig(boolean enabled, PrestigeSettings prestige, AutorankSettings autorank, GuiSettings gui) {

    public RanksConfig {
        Objects.requireNonNull(prestige, "prestige");
        Objects.requireNonNull(autorank, "autorank");
        Objects.requireNonNull(gui, "gui");
    }

    public static RanksConfig from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        return new RanksConfig(
                config.getBoolean("enabled", true),
                PrestigeSettings.from(config),
                AutorankSettings.from(config),
                GuiSettings.from(config));
    }

    public record GuiSettings(boolean enabled) {

        public static GuiSettings from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            return new GuiSettings(config.getBoolean("gui.enabled", true));
        }
    }

    public record PrestigeSettings(
            boolean enabled,
            int maxLevel,
            long cost,
            List<String> requirements,
            List<String> actions,
            double rewardMultiplier) {

        public PrestigeSettings {
            Objects.requireNonNull(requirements, "requirements");
            Objects.requireNonNull(actions, "actions");
            if (maxLevel < 0) {
                throw new IllegalArgumentException("prestige max-level must not be negative: " + maxLevel);
            }
            if (cost < 0) {
                throw new IllegalArgumentException("prestige cost must not be negative: " + cost);
            }
            requirements = List.copyOf(requirements);
            actions = List.copyOf(actions);
        }

        public static PrestigeSettings from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            return new PrestigeSettings(
                    config.getBoolean("prestige.enabled", true),
                    Math.max(0, config.getInt("prestige.max-level", 0)),
                    Math.max(0L, config.getLong("prestige.cost", 0L)),
                    config.getStringList("prestige.requirements", List.of()),
                    config.getStringList("prestige.actions", List.of()),
                    config.getDouble("prestige.reward-multiplier", 1.0));
        }
    }

    public record AutorankSettings(boolean enabled, int intervalSeconds, boolean chargeCost) {

        public AutorankSettings {
            if (intervalSeconds < 1) {
                throw new IllegalArgumentException("autorank interval-seconds must be at least 1: " + intervalSeconds);
            }
        }

        public static AutorankSettings from(ConfigStore config) {
            Objects.requireNonNull(config, "config");
            return new AutorankSettings(
                    config.getBoolean("autorank.enabled", false),
                    Math.max(1, config.getInt("autorank.interval-seconds", 300)),
                    config.getBoolean("autorank.charge-cost", true));
        }

        public Duration interval() {
            return Duration.ofSeconds(intervalSeconds);
        }
    }
}
