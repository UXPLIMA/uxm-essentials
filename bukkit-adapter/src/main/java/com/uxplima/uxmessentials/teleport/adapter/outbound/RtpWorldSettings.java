package com.uxplima.uxmessentials.teleport.adapter.outbound;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.teleport.domain.SearchBudget;
import org.jspecify.annotations.NullMarked;

@NullMarked
public record RtpWorldSettings(
        double minRadius, double maxRadius, int targetSize, int lowWaterMark, SearchBudget searchBudget) {

    public RtpWorldSettings {
        Objects.requireNonNull(searchBudget, "searchBudget");
        if (maxRadius < minRadius) {
            throw new IllegalArgumentException("maxRadius must be >= minRadius");
        }
        if (targetSize < 1) {
            throw new IllegalArgumentException("targetSize must be >= 1: " + targetSize);
        }
        if (lowWaterMark < 0 || lowWaterMark > targetSize) {
            throw new IllegalArgumentException("lowWaterMark must be within [0, targetSize]");
        }
    }

    public RtpWorldSettings withRadii(double newMinRadius, double newMaxRadius) {
        return new RtpWorldSettings(newMinRadius, newMaxRadius, targetSize, lowWaterMark, searchBudget);
    }

    public static RtpWorldSettings from(ConfigStore config) {
        Objects.requireNonNull(config, "config");
        int target = Math.max(1, config.getInt("rtp.queue-target-size", 10));
        int low = Math.min(target, Math.max(0, config.getInt("rtp.queue-low-water", target / 2)));
        return new RtpWorldSettings(
                Math.max(0, config.getInt("rtp.min-radius", 100)),
                Math.max(1, config.getInt("rtp.max-radius", 5000)),
                target,
                low,
                searchBudget(config));
    }

    private static SearchBudget searchBudget(ConfigStore config) {
        return new SearchBudget(
                Math.max(1, config.getInt("rtp.max-attempts", 40)),
                Math.max(1, config.getInt("rtp.max-chunk-loads", 30)),
                Math.max(1, config.getInt("rtp.max-wall-clock-ms", 2500)));
    }
}
