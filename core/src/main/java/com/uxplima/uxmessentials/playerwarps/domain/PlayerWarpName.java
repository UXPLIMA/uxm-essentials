package com.uxplima.uxmessentials.playerwarps.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

public record PlayerWarpName(String value) {

    public static final int MIN_LENGTH = 3;

    public static final int MAX_LENGTH = 32;

    private static final Pattern CHARSET = Pattern.compile("[a-z0-9_-]+");

    public PlayerWarpName {
        Objects.requireNonNull(value, "value");
        if (value.length() < MIN_LENGTH || value.length() > MAX_LENGTH) {
            throw new IllegalArgumentException(
                    "player warp name must be " + MIN_LENGTH + ".." + MAX_LENGTH + " characters: " + value);
        }
        if (!CHARSET.matcher(value).matches()) {
            throw new IllegalArgumentException("player warp name must match [a-z0-9_-]: " + value);
        }
    }

    public static PlayerWarpName of(String raw) {
        Objects.requireNonNull(raw, "raw");
        return new PlayerWarpName(raw.strip().toLowerCase(Locale.ROOT));
    }

    @Override
    public String toString() {
        return value;
    }
}
