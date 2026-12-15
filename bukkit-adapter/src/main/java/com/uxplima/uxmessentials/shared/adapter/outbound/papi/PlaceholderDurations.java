package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.time.Duration;

final class PlaceholderDurations {

    private PlaceholderDurations() {}

    static String compact(Duration duration) {
        long total = Math.max(0, duration.toSeconds());
        if (total == 0) {
            return "0s";
        }
        long days = total / 86_400;
        long hours = total % 86_400 / 3_600;
        long minutes = total % 3_600 / 60;
        long seconds = total % 60;
        StringBuilder out = new StringBuilder();
        append(out, days, 'd');
        append(out, hours, 'h');
        append(out, minutes, 'm');
        append(out, seconds, 's');
        return out.toString();
    }

    private static void append(StringBuilder out, long value, char unit) {
        if (value > 0) {
            out.append(value).append(unit);
        }
    }
}
