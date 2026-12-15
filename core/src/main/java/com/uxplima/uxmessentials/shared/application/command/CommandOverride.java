package com.uxplima.uxmessentials.shared.application.command;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record CommandOverride(
        boolean enabled,
        Optional<String> name,
        List<String> aliases,
        Optional<Boolean> gui,
        Map<String, List<String>> localizedAliases) {

    public CommandOverride(boolean enabled, Optional<String> name, List<String> aliases, Optional<Boolean> gui) {
        this(enabled, name, aliases, gui, Map.of());
    }

    public CommandOverride {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(aliases, "aliases");
        Objects.requireNonNull(gui, "gui");
        Objects.requireNonNull(localizedAliases, "localizedAliases");
        aliases = List.copyOf(aliases);
        Map<String, List<String>> snapshot = new LinkedHashMap<>();
        localizedAliases.forEach((locale, values) -> snapshot.put(locale, List.copyOf(values)));
        localizedAliases = Collections.unmodifiableMap(snapshot);
    }
}
