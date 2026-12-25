package com.uxplima.uxmessentials.bootstrap.health;

import java.util.Objects;

import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import com.uxplima.uxmessentials.shared.application.module.ModuleRegistry;
import com.uxplima.uxmessentials.shared.application.port.ConfigStore;
import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class ModuleCountHealthCheck implements HealthCheck {

    private final ModuleRegistry registry;
    private final ConfigStore config;

    public ModuleCountHealthCheck(ModuleRegistry registry, ConfigStore config) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public String name() {
        return "modules";
    }

    @Override
    public HealthResult check() {
        int total = registry.all().size();
        int enabled = registry.enabledModules(config).size();
        return HealthResult.ok(DoctorMessageKey.MODULES_ON, "on", enabled, "total", total);
    }
}
