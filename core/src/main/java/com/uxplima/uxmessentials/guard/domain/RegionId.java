package com.uxplima.uxmessentials.guard.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record RegionId(String value) implements Comparable<RegionId> {

    private static final Pattern SHAPE = Pattern.compile("[a-z0-9][a-z0-9_-]{0,63}");

    public static final RegionId WORLD_DEFAULTS = new RegionId("__world__");

    public RegionId {
        Objects.requireNonNull(value, "value");
        if (!value.equals("__world__") && !SHAPE.matcher(value).matches()) {
            throw new IllegalArgumentException("not a region id: " + value);
        }
    }

    public static RegionId of(String raw) {
        return new RegionId(Objects.requireNonNull(raw, "raw").strip().toLowerCase(Locale.ROOT));
    }

    public static boolean valid(String raw) {
        return SHAPE.matcher(raw.strip().toLowerCase(Locale.ROOT)).matches();
    }

    @Override
    public int compareTo(RegionId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value;
    }
}
