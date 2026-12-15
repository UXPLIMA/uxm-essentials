package com.uxplima.uxmessentials.itemworld.domain;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public record PowertoolBinding(String itemKey, List<String> commands) {

    public PowertoolBinding {
        Objects.requireNonNull(itemKey, "itemKey");
        Objects.requireNonNull(commands, "commands");
        if (itemKey.isBlank()) {
            throw new IllegalArgumentException("powertool item key must not be blank");
        }
        commands = List.copyOf(commands);
        for (String command : commands) {
            if (command.isBlank()) {
                throw new IllegalArgumentException("powertool command line must not be blank");
            }
        }
    }

    public static PowertoolBinding single(String itemKey, String command) {
        Objects.requireNonNull(command, "command");
        String normalised = command.startsWith("/") ? command.substring(1) : command;
        return new PowertoolBinding(itemKey, List.of(normalised));
    }

    public static PowertoolBinding cleared(String itemKey) {
        return new PowertoolBinding(itemKey, List.of());
    }

    public boolean isClear() {
        return commands.isEmpty();
    }

    public Optional<String> firstCommand() {
        return commands.isEmpty() ? Optional.empty() : Optional.of(commands.get(0));
    }
}
