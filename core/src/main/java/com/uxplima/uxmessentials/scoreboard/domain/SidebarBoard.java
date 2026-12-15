package com.uxplima.uxmessentials.scoreboard.domain;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.display.DisplayCondition;

public record SidebarBoard(String name, DisplayContent content, DisplayCondition condition, int priority) {

    public SidebarBoard {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(condition, "condition");
        if (name.isBlank()) {
            throw new IllegalArgumentException("a sidebar board name must not be blank");
        }
    }
}
