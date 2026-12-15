package com.uxplima.uxmessentials.nametags.domain;

import java.util.List;
import java.util.Objects;

import com.uxplima.uxmessentials.shared.display.DisplayCondition;

public record NametagFormat(
        String name,
        DisplayCondition condition,
        int priority,
        List<String> lines,
        NametagAppearance appearance,
        NametagVisibility visibility) {

    public NametagFormat {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(lines, "lines");
        Objects.requireNonNull(appearance, "appearance");
        Objects.requireNonNull(visibility, "visibility");
        if (name.isBlank()) {
            throw new IllegalArgumentException("a nametag format name must not be blank");
        }
        lines = List.copyOf(lines);
    }
}
