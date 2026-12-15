package com.uxplima.uxmessentials.shared.adapter.outbound.hud;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;
import org.spongepowered.configurate.ConfigurationNode;

@NullMarked
public final class RefreshCadence {

    private static final long DEFAULT_TICKS = 20L;
    private static final long MILLIS_PER_TICK = 50L;
    private static final String KEY = "refresh-ticks";

    private RefreshCadence() {}

    public static Duration of(ConfigurationNode node) {
        return toDuration(node.getLong(DEFAULT_TICKS));
    }

    public static Duration resolve(ConfigurationNode root, ConfigurationNode block, String blockName, Logger log) {
        Objects.requireNonNull(log, "log");
        ConfigurationNode top = root.node(KEY);
        ConfigurationNode own = block.node(KEY);
        if (own.virtual()) {
            return of(top);
        }
        if (top.virtual()) {
            return of(own);
        }
        long topTicks = top.getLong(DEFAULT_TICKS);
        long ownTicks = own.getLong(DEFAULT_TICKS);
        if (topTicks == DEFAULT_TICKS && ownTicks != DEFAULT_TICKS) {
            return toDuration(ownTicks);
        }
        if (topTicks != DEFAULT_TICKS && ownTicks != DEFAULT_TICKS && topTicks != ownTicks) {
            log.warn("event=refresh_ticks_conflict used={} ignored={}", KEY, blockName + "." + KEY);
        }
        return toDuration(topTicks);
    }

    private static Duration toDuration(long ticks) {
        return Duration.ofMillis((ticks > 0L ? ticks : DEFAULT_TICKS) * MILLIS_PER_TICK);
    }
}
