package com.uxplima.uxmessentials.kits.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

import com.uxplima.uxmessentials.shared.domain.InvalidNameException;

public record KitId(String value) {

    public static final int MAX_LENGTH = 64;

    private static final Pattern FILE_SAFE = Pattern.compile("[\\p{L}\\p{N}_-]+");

    public KitId {
        Objects.requireNonNull(value, "value");
    }

    public static KitId of(String raw) {
        Objects.requireNonNull(raw, "raw");
        String normalised = raw.strip().toLowerCase(Locale.ROOT);
        if (normalised.isEmpty()) {
            throw new InvalidNameException("kit id must not be blank", MAX_LENGTH);
        }
        if (normalised.length() > MAX_LENGTH) {
            throw new InvalidNameException("kit id must be at most " + MAX_LENGTH + " characters", MAX_LENGTH);
        }
        return new KitId(normalised);
    }

    public static boolean creatable(String raw) {
        Objects.requireNonNull(raw, "raw");
        String normalised = raw.strip().toLowerCase(Locale.ROOT);
        return normalised.length() <= MAX_LENGTH
                && FILE_SAFE.matcher(normalised).matches();
    }

    @Override
    public String toString() {
        return value;
    }
}
