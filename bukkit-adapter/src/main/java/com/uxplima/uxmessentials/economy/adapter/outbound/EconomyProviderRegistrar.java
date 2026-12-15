package com.uxplima.uxmessentials.economy.adapter.outbound;

import java.util.Objects;

import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.ServicesManager;

import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EconomyProviderRegistrar {

    private final ServicesManager services;
    private final Plugin plugin;
    private final Logger log;
    private final ServicePriority priority;

    public EconomyProviderRegistrar(ServicesManager services, Plugin plugin, Logger log, ServicePriority priority) {
        this.services = Objects.requireNonNull(services, "services");
        this.plugin = Objects.requireNonNull(plugin, "plugin");
        this.log = Objects.requireNonNull(log, "log");
        this.priority = Objects.requireNonNull(priority, "priority");
    }

    public EconomyProvider registerOrDefer(EconomyProvider nativeProvider) {
        Objects.requireNonNull(nativeProvider, "nativeProvider");
        RegisteredServiceProvider<EconomyProvider> existing = services.getRegistration(EconomyProvider.class);
        if (existing != null) {
            String owner = existing.getPlugin().getName();
            log.info("event=economy_provider_deferred to={}", owner);
            return existing.getProvider();
        }
        services.register(EconomyProvider.class, nativeProvider, plugin, priority);
        log.info("event=economy_provider_registered priority={}", priority);
        return nativeProvider;
    }

    public void unregister(EconomyProvider provider) {
        services.unregister(EconomyProvider.class, Objects.requireNonNull(provider, "provider"));
    }
}
