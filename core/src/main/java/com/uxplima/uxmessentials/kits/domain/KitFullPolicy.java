package com.uxplima.uxmessentials.kits.domain;

import java.util.Locale;

import org.jspecify.annotations.Nullable;

public enum KitFullPolicy {
    DROP,

    DENY;

    public String token() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static KitFullPolicy parse(@Nullable String raw) {
        if (raw == null) {
            return DROP;
        }
        String normalized = raw.strip().toUpperCase(Locale.ROOT);
        for (KitFullPolicy policy : values()) {
            if (policy.name().equals(normalized)) {
                return policy;
            }
        }
        return DROP;
    }
}
