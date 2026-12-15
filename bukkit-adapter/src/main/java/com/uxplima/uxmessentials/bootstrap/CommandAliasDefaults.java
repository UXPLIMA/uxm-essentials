package com.uxplima.uxmessentials.bootstrap;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import com.uxplima.uxmessentials.shared.application.command.CommandDefinition;
import com.uxplima.uxmessentials.shared.application.command.CommandSpec;
import com.uxplima.uxmessentials.shared.application.command.CommandSpecCatalog;

public final class CommandAliasDefaults {

    private CommandAliasDefaults() {}

    public static List<CommandDefinition> augment(List<CommandDefinition> defs) {
        Objects.requireNonNull(defs, "defs");
        List<CommandDefinition> out = new ArrayList<>(defs.size());
        for (CommandDefinition def : defs) {
            Optional<CommandSpec> spec = CommandSpecCatalog.find(def.id().value());
            out.add(spec.isEmpty() ? def : new CommandDefinition(def.id(), def.defaultName(), merge(def, spec.get())));
        }
        return List.copyOf(out);
    }

    private static List<String> merge(CommandDefinition def, CommandSpec spec) {
        Set<String> merged = new LinkedHashSet<>(def.defaultAliases());
        merged.addAll(spec.aliases());
        return List.copyOf(merged);
    }
}
