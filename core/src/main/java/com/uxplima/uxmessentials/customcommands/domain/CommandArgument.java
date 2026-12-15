package com.uxplima.uxmessentials.customcommands.domain;

import java.util.Objects;
import java.util.Optional;

public record CommandArgument(
        String name,
        ArgumentKind kind,
        boolean optional,
        boolean rest,
        Optional<Double> min,
        Optional<Double> max,
        boolean textInCommands) {

    public CommandArgument {
        name = Objects.requireNonNull(name, "name").strip();
        if (name.isBlank()) {
            throw new IllegalArgumentException("command argument name must not be blank");
        }
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(min, "min");
        Objects.requireNonNull(max, "max");
    }

    public CommandArgument(
            String name,
            ArgumentKind kind,
            boolean optional,
            boolean rest,
            Optional<Double> min,
            Optional<Double> max) {
        this(name, kind, optional, rest, min, max, false);
    }

    public static CommandArgument of(String name, ArgumentKind kind) {
        return new CommandArgument(name, kind, false, false, Optional.empty(), Optional.empty());
    }
}
