package com.uxplima.uxmessentials.bossbar.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

import com.uxplima.uxmessentials.shared.display.DisplayCondition;

public record BossBarDefinition(
        String id,
        String text,
        String color,
        String style,
        String progress,
        DisplayCondition condition,
        Optional<BossBarWindow> window,
        boolean announcementOnly) {

    private static final Pattern ID = Pattern.compile("[A-Za-z0-9_-]+");

    public BossBarDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(style, "style");
        Objects.requireNonNull(progress, "progress");
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(window, "window");
        if (!ID.matcher(id).matches()) {
            throw new IllegalArgumentException("a boss bar id is letters, digits, dashes and underscores: " + id);
        }
    }
}
