package com.uxplima.uxmessentials.bootstrap.health;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import com.uxplima.uxmessentials.shared.application.health.HealthStatus;
import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;
import com.uxplima.uxmessentials.shared.domain.message.MessageLine;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class CommandConflictHealthCheck implements HealthCheck {

    private static final List<Conflict> CONFLICTS = List.of(
            new Conflict("Essentials", DoctorMessageKey.CONFLICTS_ESSENTIALS),
            new Conflict("CMI", DoctorMessageKey.CONFLICTS_CMI),
            new Conflict("Multiverse-Core", DoctorMessageKey.CONFLICTS_MULTIVERSE));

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
        List<MessageLine> lines = new ArrayList<>();
        for (Conflict conflict : CONFLICTS) {
            if (installed(conflict.plugin())) {
                lines.add(MessageLine.of(conflict.overlap(), "plugin", conflict.plugin()));
            }
        }
        if (lines.isEmpty()) {
            return HealthResult.ok(DoctorMessageKey.CONFLICTS_NONE);
        }
        lines.add(MessageLine.of(DoctorMessageKey.CONFLICTS_FIX));
        return new HealthResult(HealthStatus.WARN, lines);
    }

    private boolean installed(String pluginName) {
        Plugin plugin = plugins.getPlugin(pluginName);
        return plugin != null && plugin.isEnabled();
    }

    private record Conflict(String plugin, DoctorMessageKey overlap) {

        Conflict {
            Objects.requireNonNull(plugin, "plugin");
            Objects.requireNonNull(overlap, "overlap");
        }
    }
}
