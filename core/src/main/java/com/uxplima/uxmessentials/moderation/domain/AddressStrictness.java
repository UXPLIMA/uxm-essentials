package com.uxplima.uxmessentials.moderation.domain;

import java.util.Locale;

import org.jspecify.annotations.Nullable;

public enum AddressStrictness {
    NORMAL,
    STRICT;

    public static AddressStrictness parse(@Nullable String raw) {
        if (raw == null || raw.isBlank()) {
            return NORMAL;
        }
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return NORMAL;
        }
    }

    public boolean fansOutToIps() {
        return this == STRICT;
    }
}
