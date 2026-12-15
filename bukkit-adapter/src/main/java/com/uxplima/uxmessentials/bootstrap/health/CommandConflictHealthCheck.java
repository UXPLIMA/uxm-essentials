package com.uxplima.uxmessentials.bootstrap.health;

import java.util.List;
import java.util.Objects;

import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommandConflictHealthCheck implements HealthCheck {

    private static final List<Conflict> CONFLICTS = List.of(
            new Conflict("Essentials", "homes, warps, economy and most player commands"),
            new Conflict("CMI", "homes, warps, economy, moderation and most player commands"),
            new Conflict("Multiverse-Core", "world management commands"));

    private final PluginManager plugins;

    public CommandConflictHealthCheck(PluginManager plugins) {
        this.plugins = Objects.requireNonNull(plugins, "plugins");
    }

    @Override
    public String name() {
        return "command-conflicts";
    }

    @Override
    public HealthResult check() {
        List<String> found = CONFLICTS.stream()
                .filter(conflict -> installed(conflict.plugin()))
                .map(conflict -> conflict.plugin() + " (" + conflict.surface() + ")")
                .toList();
        if (found.isEmpty()) {
            return HealthResult.ok("no plugin with overlapping commands installed");
        }
        return HealthResult.warn("commands may be shadowed by " + String.join(", ", found)
                + "; whichever plugin registers a name first wins, so disable the overlapping module on one side");
    }

    private boolean installed(String pluginName) {
        Plugin plugin = plugins.getPlugin(pluginName);
        return plugin != null && plugin.isEnabled();
    }

    private record Conflict(String plugin, String surface) {

        Conflict {
            Objects.requireNonNull(plugin, "plugin");
            Objects.requireNonNull(surface, "surface");
        }
    }
}
