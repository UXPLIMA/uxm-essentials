package com.uxplima.uxmessentials.customcommands.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;

public record CustomCommandId(String value) {

    private static final Pattern SHAPE = Pattern.compile("[a-z0-9][a-z0-9_-]*");

    public CustomCommandId {
        Objects.requireNonNull(value, "value");
        if (!SHAPE.matcher(value).matches()) {
            throw new IllegalArgumentException("custom command id must match [a-z0-9][a-z0-9_-]*: " + value);
        }
    }

    public static CustomCommandId of(String raw) {
        Objects.requireNonNull(raw, "raw");
        return new CustomCommandId(raw.strip().toLowerCase(Locale.ROOT));
    }

    public static boolean valid(@Nullable String raw) {
        return raw != null
                && SHAPE.matcher(raw.strip().toLowerCase(Locale.ROOT)).matches();
    }

    @Override
    public String toString() {
        return value;
    }
}
