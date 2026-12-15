package com.uxplima.uxmessentials.api.view;

import java.util.Objects;
import java.util.Optional;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record UxmCommandCheck(
        String command, boolean allowed, UxmCommandRule rule, Optional<String> group, Optional<String> world) {

    public UxmCommandCheck {
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(rule, "rule");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(world, "world");
    }

    public boolean blocked() {
        return !allowed;
    }
}
