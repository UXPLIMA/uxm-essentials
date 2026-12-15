package com.uxplima.uxmessentials.security.adapter;

import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ReportedBrand {

    public static final int MAX_LENGTH = 64;

    private static final char PERCENT_SIGN = '％';

    private ReportedBrand() {}

    public static String shown(String reported) {
        Objects.requireNonNull(reported, "reported");
        StringBuilder kept = new StringBuilder(Math.min(reported.length(), MAX_LENGTH));
        reported.codePoints()
                .filter(point -> !Character.isISOControl(point))
                .limit(MAX_LENGTH)
                .forEach(point -> kept.appendCodePoint(point == '%' ? PERCENT_SIGN : point));
        return kept.toString();
    }
}
