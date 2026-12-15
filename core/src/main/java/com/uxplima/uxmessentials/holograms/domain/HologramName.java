package com.uxplima.uxmessentials.holograms.domain;

import java.util.Locale;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.domain.InvalidNameException;

public record HologramName(String value) {

    public static final int MAX_LENGTH = 64;

    public HologramName {
        Objects.requireNonNull(value, "value");
    }

    public static HologramName of(String raw) {
        Objects.requireNonNull(raw, "raw");
        String normalised = raw.strip().toLowerCase(Locale.ROOT);
        if (normalised.isEmpty()) {
            throw new InvalidNameException("hologram name must not be blank", MAX_LENGTH);
        }
        if (normalised.length() > MAX_LENGTH) {
            throw new InvalidNameException("hologram name must be at most " + MAX_LENGTH + " characters", MAX_LENGTH);
        }
        return new HologramName(normalised);
    }

    @Override
    public String toString() {
        return value;
    }
}
