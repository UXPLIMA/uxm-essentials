package com.uxplima.uxmessentials.invrollback.application;

import java.util.Objects;

import com.uxplima.uxmessentials.invrollback.domain.RetentionPolicy;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;

public record InvrollbackConfig(
        boolean enabled,
        boolean captureOnDeath,
        boolean captureOnLogout,
        boolean includeEnderchest,
        int maxPerPlayer,
        int maxAgeDays) {

    private static final int DEFAULT_MAX_PER_PLAYER = 10;
    private static final int DEFAULT_MAX_AGE_DAYS = 30;

    public static InvrollbackConfig from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        return new InvrollbackConfig(
                config.getBoolean("enabled", true),
                config.getBoolean("capture.on-death", true),
                config.getBoolean("capture.on-logout", true),
                config.getBoolean("include-enderchest", true),
                config.getInt("retention.max-per-player", DEFAULT_MAX_PER_PLAYER),
                config.getInt("retention.max-age-days", DEFAULT_MAX_AGE_DAYS));
    }

    public RetentionPolicy retentionPolicy() {
        return new RetentionPolicy(maxPerPlayer, maxAgeDays);
    }
}
