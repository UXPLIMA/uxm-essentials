package com.uxplima.uxmessentials.shared.application.command;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public record EffectiveCommand(
        CommandId id,
        String name,
        List<String> aliases,
        Map<String, List<String>> localizedAliases,
        boolean enabled,
        boolean gui) {

    public EffectiveCommand(CommandId id, String name, List<String> aliases, boolean enabled, boolean gui) {
        this(id, name, aliases, Map.of(), enabled, gui);
    }

    public EffectiveCommand {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(aliases, "aliases");
        Objects.requireNonNull(localizedAliases, "localizedAliases");
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("effective name must not be blank");
        }
        aliases = List.copyOf(aliases);
        Map<String, List<String>> snapshot = new LinkedHashMap<>();
        localizedAliases.forEach((locale, values) -> snapshot.put(locale, List.copyOf(values)));
        localizedAliases = Collections.unmodifiableMap(snapshot);
    }

    public List<String> registrationAliases() {
        LinkedHashSet<String> all = new LinkedHashSet<>(aliases);
        localizedAliases.values().forEach(all::addAll);
        return List.copyOf(all);
    }
}
