package com.uxplima.uxmessentials.economy.application;

import java.util.Locale;

public enum AmountFormat {
    FULL,

    COMPACT;

    public static AmountFormat fromConfig(String raw) {
        return COMPACT.token().equalsIgnoreCase(raw.strip()) ? COMPACT : FULL;
    }

    public String token() {
        return name().toLowerCase(Locale.ROOT);
    }
}
