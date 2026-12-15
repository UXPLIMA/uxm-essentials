package com.uxplima.uxmessentials.moderation.domain;

import java.time.Duration;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SanctionDuration {

    private static final Pattern UNIT = Pattern.compile("(\\d+)([smhdw])");

    private SanctionDuration() {}

    public static Parsed parse(String raw) {
        String trimmed = raw == null ? "" : raw.trim().toLowerCase(java.util.Locale.ROOT);
        if (trimmed.isEmpty() || trimmed.equals("permanent") || trimmed.equals("perm")) {
            return Parsed.permanent();
        }
        Matcher matcher = UNIT.matcher(trimmed);
        Duration total = Duration.ZERO;
        int matchedEnd = 0;
        boolean any = false;
        while (matcher.find()) {
            if (matcher.start() != matchedEnd) {
                return Parsed.ofMalformed();
            }
            total = total.plus(
                    unit(Long.parseLong(matcher.group(1)), matcher.group(2).charAt(0)));
            matchedEnd = matcher.end();
            any = true;
        }
        if (!any || matchedEnd != trimmed.length() || total.isZero() || total.isNegative()) {
            return Parsed.ofMalformed();
        }
        return Parsed.timed(total);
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

    public static String format(Duration duration) {
        long seconds = Math.max(0, duration.toSeconds());
        if (seconds == 0) {
            return "0s";
        }
        StringBuilder out = new StringBuilder();
        seconds = appendUnit(out, seconds, 604_800L, 'w');
        seconds = appendUnit(out, seconds, 86_400L, 'd');
        seconds = appendUnit(out, seconds, 3_600L, 'h');
        seconds = appendUnit(out, seconds, 60L, 'm');
        appendUnit(out, seconds, 1L, 's');
        return out.toString();
    }

    public static String readable(Duration duration) {
        return format(duration).replaceAll("(?<=[wdhms])(?=\\d)", " ");
    }

    private static long appendUnit(StringBuilder out, long seconds, long unitSeconds, char suffix) {
        long count = seconds / unitSeconds;
        if (count > 0) {
            out.append(count).append(suffix);
        }
        return seconds % unitSeconds;
    }

    public record Parsed(boolean malformed, Optional<Duration> duration) {

        static Parsed permanent() {
            return new Parsed(false, Optional.empty());
        }

        static Parsed timed(Duration duration) {
            return new Parsed(false, Optional.of(duration));
        }

        static Parsed ofMalformed() {
            return new Parsed(true, Optional.empty());
        }

        public boolean isPermanent() {
            return !malformed && duration.isEmpty();
        }
    }
}
