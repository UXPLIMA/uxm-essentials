package com.uxplima.uxmessentials.tablist.domain;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

import com.uxplima.uxmessentials.shared.display.DisplayCondition;

public record TablistFormat(
        String name,
        DisplayCondition condition,
        int priority,
        TablistContent content,
        Optional<String> nameFormat,
        OptionalInt sortOrder,
        Optional<TablistSkinSource> skin,
        TablistLayout layout,
        boolean suppressRealPlayers) {

    public TablistFormat {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(condition, "condition");
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(nameFormat, "nameFormat");
        Objects.requireNonNull(sortOrder, "sortOrder");
        Objects.requireNonNull(skin, "skin");
        Objects.requireNonNull(layout, "layout");
        if (name.isBlank()) {
            throw new IllegalArgumentException("a tablist format name must not be blank");
        }
    }

    public TablistFormat(
            String name,
            DisplayCondition condition,
            int priority,
            TablistContent content,
            Optional<String> nameFormat,
            OptionalInt sortOrder,
            Optional<TablistSkinSource> skin,
            TablistLayout layout) {
        this(name, condition, priority, content, nameFormat, sortOrder, skin, layout, false);
    }

    public TablistFormat(
            String name,
            DisplayCondition condition,
            int priority,
            TablistContent content,
            Optional<String> nameFormat,
            OptionalInt sortOrder,
            Optional<TablistSkinSource> skin) {
        this(name, condition, priority, content, nameFormat, sortOrder, skin, TablistLayout.empty(), false);
    }

    public TablistFormat(
            String name,
            DisplayCondition condition,
            int priority,
            TablistContent content,
            Optional<String> nameFormat,
            OptionalInt sortOrder) {
        this(name, condition, priority, content, nameFormat, sortOrder, Optional.empty(), TablistLayout.empty(), false);
    }
}
