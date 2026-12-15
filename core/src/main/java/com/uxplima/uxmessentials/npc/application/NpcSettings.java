package com.uxplima.uxmessentials.npc.application;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public final class NpcSettings {

    private static final double DEFAULT_LOOK_RANGE = 12.0;
    private static final long DEFAULT_LOOK_PERIOD_TICKS = 3;
    private static final long DEFAULT_CLICK_COOLDOWN_MILLIS = 500;
    private static final String DEFAULT_MINESKIN_API_KEY = "";
    private static final long DEFAULT_NPC_LIMIT = -1;

    private final ConfigStore config;

    public NpcSettings(ConfigStore config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public double lookRange() {
        return Math.max(0.0, config.getDouble("look-at-player.range", DEFAULT_LOOK_RANGE));
    }

    public Duration lookPeriod() {
        long ticks = Math.max(1L, config.getLong("look-at-player.tick-period", DEFAULT_LOOK_PERIOD_TICKS));
        return Duration.ofMillis(ticks * 50L);
    }

    public Duration clickCooldown() {
        long millis = Math.max(0L, config.getLong("click-cooldown-millis", DEFAULT_CLICK_COOLDOWN_MILLIS));
        return Duration.ofMillis(millis);
    }

    public String mineSkinApiKey() {
        return config.getString("skin.mineskin-api-key", DEFAULT_MINESKIN_API_KEY)
                .strip();
    }

    public int defaultLimit() {
        return (int) Math.max(-1L, config.getLong("default-limit", DEFAULT_NPC_LIMIT));
    }

    public List<String> blockedCommands() {
        return config.getStringList("blocked-commands", List.of());
    }
}
