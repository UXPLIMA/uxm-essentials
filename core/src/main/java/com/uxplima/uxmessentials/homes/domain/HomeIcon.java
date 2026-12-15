package com.uxplima.uxmessentials.homes.domain;

import java.util.Locale;
import java.util.Objects;

public record HomeIcon(String materialName) {

    public HomeIcon {
        Objects.requireNonNull(materialName, "materialName");
    }

    public static HomeIcon of(String raw) {
        Objects.requireNonNull(raw, "raw");
        String token = raw.strip().toUpperCase(Locale.ROOT);
        if (token.isEmpty()) {
            throw new IllegalArgumentException("home icon must not be blank");
        }
        return new HomeIcon(token);
    }

    @Override
    public String toString() {
        return materialName;
    }
}
