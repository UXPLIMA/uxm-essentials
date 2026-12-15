package com.uxplima.uxmessentials.presence.adapter;

import java.time.Duration;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.uxplima.uxmessentials.presence.domain.ActivityKind;
import com.uxplima.uxmessentials.presence.domain.ActivityPolicy;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PresenceSettings {

    private static final long DEFAULT_IDLE_THRESHOLD_SECONDS = 300L;
    private static final long DEFAULT_SWEEP_SECONDS = 15L;
    private static final double DEFAULT_MOVE_THRESHOLD_BLOCKS = 0.0;

    private final Duration idleThreshold;
    private final Duration sweepInterval;
    private final ActivityPolicy activityPolicy;
    private final double moveThresholdBlocks;
    private final boolean disablePickupWhileAfk;
    private final boolean sleepIgnoresAfk;

    public PresenceSettings(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        this.idleThreshold =
                Duration.ofSeconds(config.getLong("afk-idle-threshold-seconds", DEFAULT_IDLE_THRESHOLD_SECONDS));
        this.sweepInterval = Duration.ofSeconds(config.getLong("afk-sweep-seconds", DEFAULT_SWEEP_SECONDS));
        this.activityPolicy = ActivityPolicy.ignoring(readIgnoredKinds(config));
        this.moveThresholdBlocks =
                Math.max(0.0, config.getDouble("anti-afk.move-threshold-blocks", DEFAULT_MOVE_THRESHOLD_BLOCKS));
        this.disablePickupWhileAfk = config.getBoolean("anti-afk.disable-pickup-while-afk", false);
        this.sleepIgnoresAfk = config.getBoolean("anti-afk.sleep-ignores-afk", false);
    }

    public Duration idleThreshold() {
        return idleThreshold;
    }

    public Duration sweepInterval() {
        return sweepInterval;
    }

    public ActivityPolicy activityPolicy() {
        return activityPolicy;
    }

    public double moveThresholdBlocks() {
        return moveThresholdBlocks;
    }

    public boolean disablePickupWhileAfk() {
        return disablePickupWhileAfk;
    }

    public boolean sleepIgnoresAfk() {
        return sleepIgnoresAfk;
    }

    private static Set<ActivityKind> readIgnoredKinds(ConfigStore config) {
        EnumSet<ActivityKind> ignored = EnumSet.noneOf(ActivityKind.class);
        for (String token : config.getStringList("anti-afk.ignored-activity", List.of())) {
            ActivityKind.fromToken(token).ifPresent(ignored::add);
        }
        return ignored;
    }
}
