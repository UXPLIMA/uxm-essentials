package com.uxplima.uxmessentials.warps.domain;

import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public record WelcomeMessage(String message, String type) {

    public static final Set<String> VALID_TYPES = Set.of("CHAT", "ACTION_BAR", "TITLE", "SUBTITLE", "BOSS_BAR");

    public WelcomeMessage {
        Objects.requireNonNull(message, "message");
        Objects.requireNonNull(type, "type");
        type = normalizeType(type);
    }

    private static String normalizeType(String type) {
        String upper = type.toUpperCase(Locale.ROOT).trim();
        return VALID_TYPES.contains(upper) ? upper : "CHAT";
    }
}
