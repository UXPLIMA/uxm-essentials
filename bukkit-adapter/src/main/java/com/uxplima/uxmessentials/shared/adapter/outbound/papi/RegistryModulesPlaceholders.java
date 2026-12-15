package com.uxplima.uxmessentials.shared.adapter.outbound.papi;

import java.util.Objects;
import java.util.Set;

import org.jspecify.annotations.NullMarked;

@NullMarked
public final class RegistryModulesPlaceholders implements ModulesPlaceholders {

    private final Set<String> enabled;

    public RegistryModulesPlaceholders(Set<String> enabled) {
        this.enabled = Set.copyOf(Objects.requireNonNull(enabled, "enabled"));
    }

    @Override
    public boolean enabled(String moduleId) {
        return enabled.contains(Objects.requireNonNull(moduleId, "moduleId"));
    }
}
