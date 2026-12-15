package com.uxplima.uxmessentials.customcommands.domain;

import java.util.Map;
import java.util.Objects;

import com.uxplima.uxmessentials.customcommands.domain.CommandLineArguments.Line;

public record ChainArguments(
        Map<String, String> typed, Map<String, String> forPlayerLines, Map<String, String> forPrivilegedLines) {

    public ChainArguments {
        typed = Map.copyOf(Objects.requireNonNull(typed, "typed"));
        forPlayerLines = Map.copyOf(Objects.requireNonNull(forPlayerLines, "forPlayerLines"));
        forPrivilegedLines = Map.copyOf(Objects.requireNonNull(forPrivilegedLines, "forPrivilegedLines"));
    }

    public static ChainArguments of(CustomCommand command, Map<String, String> typed) {
        return new ChainArguments(
                typed,
                CommandLineArguments.fitFor(Line.PLAYER, command, typed),
                CommandLineArguments.fitFor(Line.PRIVILEGED, command, typed));
    }

    public Map<String, String> forLine(Line line) {
        return switch (line) {
            case PLAYER -> forPlayerLines;
            case PRIVILEGED -> forPrivilegedLines;
        };
    }
}
