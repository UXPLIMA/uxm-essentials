package com.uxplima.uxmessentials.bootstrap.health;

import java.util.Objects;

import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicesManager;

import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.shared.application.health.HealthCheck;
import com.uxplima.uxmessentials.shared.application.health.HealthResult;
import com.uxplima.uxmessentials.shared.domain.message.DoctorMessageKey;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EconomyProviderHealthCheck implements HealthCheck {

    private final ServicesManager services;
    private final Plugin plugin;

    public EconomyProviderHealthCheck(ServicesManager services, Plugin plugin) {
        this.services = Objects.requireNonNull(services, "services");
        this.plugin = Objects.requireNonNull(plugin, "plugin");
    }

    @Override
    public String name() {
        return "economy-provider";
    }

    @Override
    public HealthResult check() {
        RegisteredServiceProvider<EconomyProvider> registration = services.getRegistration(EconomyProvider.class);
        if (registration == null) {
            return HealthResult.warn(DoctorMessageKey.ECONOMY_NONE);
        }
        Plugin owner = registration.getPlugin();
        if (owner.equals(plugin)) {
            return HealthResult.ok(DoctorMessageKey.ECONOMY_OURS);
        }
        return HealthResult.warn(DoctorMessageKey.ECONOMY_OTHER, "plugin", owner.getName());
    }
}
