package com.uxplima.uxmessentials.economy.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record CurrencyId(String value) {

    private static final Pattern VALID = Pattern.compile("[a-z][a-z0-9-]*");

    public static final int MAX_LENGTH = 32;

    public CurrencyId {
        Objects.requireNonNull(value, "value");
        if (!VALID.matcher(value).matches()) {
            throw new IllegalArgumentException(
                    "currency id must be lowercase letters/digits/hyphen, starting with a letter: " + value);
        }
        if (value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException("currency id must be at most " + MAX_LENGTH + " characters: " + value);
        }
    }

    public static CurrencyId of(String raw) {
        Objects.requireNonNull(raw, "raw");
        return new CurrencyId(raw.strip().toLowerCase(Locale.ROOT));
    }

    @Override
    public String toString() {
        return value;
    }
}
