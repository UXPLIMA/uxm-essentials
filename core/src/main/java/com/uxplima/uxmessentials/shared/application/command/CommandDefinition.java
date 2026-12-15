package com.uxplima.uxmessentials.shared.application.command;

import java.util.List;
import java.util.Objects;

public record CommandDefinition(CommandId id, String defaultName, List<String> defaultAliases) {

    public CommandDefinition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(defaultName, "defaultName");
        Objects.requireNonNull(defaultAliases, "defaultAliases");
        defaultAliases = List.copyOf(defaultAliases);
    }
}
