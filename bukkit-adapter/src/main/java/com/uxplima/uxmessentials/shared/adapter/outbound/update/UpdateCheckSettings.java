package com.uxplima.uxmessentials.shared.adapter.outbound.update;

import java.time.Duration;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record UpdateCheckSettings(boolean enabled, String sourceUrl, boolean notifyOpsOnJoin, Duration interval) {

    private static final String ENABLED_PATH = "update-check.enabled";
    private static final String SOURCE_URL_PATH = "update-check.source-url";
    private static final String NOTIFY_PATH = "update-check.notify-ops-on-join";
    private static final String INTERVAL_HOURS_PATH = "update-check.interval-hours";

    private static final String DEFAULT_SOURCE_URL =
            "https://api.github.com/repos/UXPLIMA/uxm-essentials/releases/latest";
    private static final int DEFAULT_INTERVAL_HOURS = 12;

    public UpdateCheckSettings {
        Objects.requireNonNull(sourceUrl, "sourceUrl");
        Objects.requireNonNull(interval, "interval");
        if (interval.isNegative()) {
            throw new IllegalArgumentException("interval must not be negative");
        }
    }

    public static UpdateCheckSettings from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        boolean enabled = config.getBoolean(ENABLED_PATH, false);
        String sourceUrl = config.getString(SOURCE_URL_PATH, DEFAULT_SOURCE_URL);
        boolean notify = config.getBoolean(NOTIFY_PATH, true);
        int hours = Math.max(0, config.getInt(INTERVAL_HOURS_PATH, DEFAULT_INTERVAL_HOURS));
        return new UpdateCheckSettings(enabled, sourceUrl, notify, Duration.ofHours(hours));
    }

    public boolean repeats() {
        return !interval.isZero();
    }
}
