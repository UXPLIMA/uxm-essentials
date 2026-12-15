package com.uxplima.uxmessentials.shared.domain;

import java.time.Duration;
import java.util.Objects;

public final class DurationText {

    private DurationText() {}

    public static String humanize(Duration duration) {
        Objects.requireNonNull(duration, "duration");
        long seconds = Math.max(0, duration.toSeconds());
        if (seconds == 0) {
            return "0s";
        }
        StringBuilder out = new StringBuilder();
        long days = seconds / 86_400L;
        seconds %= 86_400L;
        long hours = seconds / 3_600L;
        seconds %= 3_600L;
        long minutes = seconds / 60L;
        seconds %= 60L;

        if (days > 0) out.append(days).append('d');
        if (hours > 0) {
            if (!out.isEmpty()) out.append(' ');
            out.append(hours).append('h');
        }
        if (minutes > 0) {
            if (!out.isEmpty()) out.append(' ');
            out.append(minutes).append('m');
        }
        if (seconds > 0) {
            if (!out.isEmpty()) out.append(' ');
            out.append(seconds).append('s');
        }
        return out.toString();
    }
}
