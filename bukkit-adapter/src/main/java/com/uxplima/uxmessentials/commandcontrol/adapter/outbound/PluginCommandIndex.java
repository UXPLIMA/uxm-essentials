package com.uxplima.uxmessentials.commandcontrol.adapter.outbound;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginIdentifiableCommand;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class PluginCommandIndex {

    private final CommandMap commandMap;

    public PluginCommandIndex(CommandMap commandMap) {
        this.commandMap = Objects.requireNonNull(commandMap, "commandMap");
    }

    public Collection<String> commandsOf(String plugin) {
        Objects.requireNonNull(plugin, "plugin");
        Set<String> labels = new LinkedHashSet<>();
        for (Map.Entry<String, Command> known : commandMap.getKnownCommands().entrySet()) {
            if (known.getValue() instanceof PluginIdentifiableCommand owned
                    && owned.getPlugin().getName().equalsIgnoreCase(plugin)) {
                labels.add(known.getKey().toLowerCase(Locale.ROOT));
            }
        }
        return labels;
    }
}
