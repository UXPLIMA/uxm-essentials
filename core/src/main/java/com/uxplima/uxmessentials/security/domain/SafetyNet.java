package com.uxplima.uxmessentials.security.domain;

import java.util.Locale;

public enum SafetyNet {
    KICK,

    ALLOW;

    public static SafetyNet parse(String raw) {
        return switch (raw.strip().toLowerCase(Locale.ROOT)) {
            case "allow", "let-in", "letin", "open", "pass" -> ALLOW;
            default -> KICK;
        };
    }
}
