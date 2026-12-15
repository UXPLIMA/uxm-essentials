package com.uxplima.uxmessentials.playerstate.application;

import java.time.Duration;

public final class PlaytimeFormat {

    private static final long MINUTES_PER_HOUR = 60L;
    private static final long HOURS_PER_DAY = 24L;

    private PlaytimeFormat() {}

    public static String compact(Duration duration) {
        long totalMinutes = Math.max(0L, duration.toMinutes());
        long days = totalMinutes / (MINUTES_PER_HOUR * HOURS_PER_DAY);
        long hours = (totalMinutes / MINUTES_PER_HOUR) % HOURS_PER_DAY;
        long minutes = totalMinutes % MINUTES_PER_HOUR;
        StringBuilder out = new StringBuilder();
        if (days > 0) {
            out.append(days).append("d ");
        }
        if (days > 0 || hours > 0) {
            out.append(hours).append("h ");
        }
        out.append(minutes).append('m');
        return out.toString();
    }
}
