package com.uxplima.uxmessentials.teleport.domain;

import java.util.Locale;
import java.util.Objects;

public record BlockTypeName(String value) {

    public BlockTypeName {
        Objects.requireNonNull(value, "value");
        if (value.isBlank()) {
            throw new IllegalArgumentException("block type name must not be blank");
        }
    }

    public static BlockTypeName of(String raw) {
        return new BlockTypeName(Objects.requireNonNull(raw, "raw").trim().toLowerCase(Locale.ROOT));
    }
}
