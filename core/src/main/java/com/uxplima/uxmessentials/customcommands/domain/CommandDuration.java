package com.uxplima.uxmessentials.customcommands.domain;

import java.time.Duration;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

public final class CommandDuration {

    private static final Pattern UNIT = Pattern.compile("(\\d+)([smhdw])");

    private CommandDuration() {}

    public static Optional<Duration> parse(@Nullable String raw) {
        String trimmed = raw == null ? "" : raw.strip().toLowerCase(Locale.ROOT);
        if (trimmed.isEmpty() || trimmed.equals("0")) {
            return Optional.of(Duration.ZERO);
        }
        Matcher matcher = UNIT.matcher(trimmed);
        Duration total = Duration.ZERO;
        int matchedEnd = 0;
        boolean any = false;
        while (matcher.find()) {
            if (matcher.start() != matchedEnd) {
                return Optional.empty();
            }
            total = total.plus(
                    unit(Long.parseLong(matcher.group(1)), matcher.group(2).charAt(0)));
            matchedEnd = matcher.end();
            any = true;
        }
        if (!any || matchedEnd != trimmed.length()) {
            return Optional.empty();
        }
        return Optional.of(total);
    }

    public static String format(Duration duration) {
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
        if (days > 0) {
            out.append(days).append('d');
        }
        if (hours > 0) {
            out.append(hours).append('h');
        }
        if (minutes > 0) {
            out.append(minutes).append('m');
        }
        if (seconds > 0) {
            out.append(seconds).append('s');
        }
        return out.toString();
    }

    private static Duration unit(long amount, char unit) {
        return switch (unit) {
            case 's' -> Duration.ofSeconds(amount);
            case 'm' -> Duration.ofMinutes(amount);
            case 'h' -> Duration.ofHours(amount);
            case 'd' -> Duration.ofDays(amount);
            case 'w' -> Duration.ofDays(amount * 7L);
            default -> Duration.ZERO;
        };
    }
}
