package com.uxplima.uxmessentials.migration.convert;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record SourceId(String value) {

    private static final Pattern VALID = Pattern.compile("[a-z][a-z0-9]*");

    public SourceId {
        Objects.requireNonNull(value, "value");
        if (!VALID.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "source id must be lowercase letters/digits, starting with a letter: " + value);
        }
    }

    public static SourceId of(String raw) {
        Objects.requireNonNull(raw, "raw");
        return new SourceId(raw.strip().toLowerCase(Locale.ROOT));
    }

    @Override
    public String toString() {
        return value;
    }
}
