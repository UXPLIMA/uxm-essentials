package com.uxplima.uxmessentials.teleport.adapter.outbound;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record RtpPoolSettings(boolean persist, int maxPerWorld, Duration staleAfter, boolean prewarmRequiresPlayers) {

    public RtpPoolSettings {
        Objects.requireNonNull(staleAfter, "staleAfter");
        if (maxPerWorld < 1) {
            throw new IllegalArgumentException("maxPerWorld must be >= 1: " + maxPerWorld);
        }
        if (staleAfter.isNegative() || staleAfter.isZero()) {
            throw new IllegalArgumentException("staleAfter must be positive: " + staleAfter);
        }
    }

    public static RtpPoolSettings from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        return new RtpPoolSettings(
                config.getBoolean("rtp.persist-pool", true),
                Math.max(1, config.getInt("rtp.pool-max-per-world", 200)),
                Duration.ofHours(Math.max(1, config.getInt("rtp.pool-stale-after-hours", 72))),
                config.getBoolean("rtp.pool-prewarm-requires-players", false));
    }
}
