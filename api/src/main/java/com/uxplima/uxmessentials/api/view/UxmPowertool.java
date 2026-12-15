package com.uxplima.uxmessentials.api.view;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.NullMarked;

@NullMarked
public record UxmPowertool(int slot, String item, List<String> commands) {

    public UxmPowertool {
        Objects.requireNonNull(item, "item");
        commands = List.copyOf(Objects.requireNonNull(commands, "commands"));
        if (slot < 0) {
            throw new IllegalArgumentException("slot must not be negative, was " + slot);
        }
    }
}
