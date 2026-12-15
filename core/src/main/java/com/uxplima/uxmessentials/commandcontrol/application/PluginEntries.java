package com.uxplima.uxmessentials.commandcontrol.application;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;

public final class PluginEntries {

    private static final String PREFIX = "plugin:";

    private PluginEntries() {}

    public static List<String> expand(List<String> entries, Function<String, Collection<String>> commandsOf) {
        Objects.requireNonNull(entries, "entries");
        Objects.requireNonNull(commandsOf, "commandsOf");
        List<String> out = new ArrayList<>(entries.size());
        for (String entry : entries) {
            if (entry == null) {
                continue;
            }
            String trimmed = entry.strip();
            boolean exception = trimmed.startsWith("!");
            String body = exception ? trimmed.substring(1).strip() : trimmed;
            if (!body.toLowerCase(Locale.ROOT).startsWith(PREFIX)) {
                out.add(entry);
                continue;
            }
            String plugin = body.substring(PREFIX.length()).strip();
            if (plugin.isEmpty()) {
                continue;
            }
            for (String command : commandsOf.apply(plugin)) {
                out.add((exception ? "!/" : "/") + command);
            }
        }
        return List.copyOf(out);
    }
}
