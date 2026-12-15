package com.uxplima.uxmessentials.economy.adapter.vault;

import java.util.Objects;

import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.ServicesManager;

import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import net.milkbowl.vault.economy.Economy;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class VaultEconomyPublisher {

    private VaultEconomyPublisher() {}

    public static void publish(
            Plugin plugin,
            EconomyProvider provider,
            Currency currency,
            ServicePriority priority,
            PlayerLookup players,
            Logger log) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(provider, "provider");
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(priority, "priority");
        Objects.requireNonNull(log, "log");
        ServicesManager services = plugin.getServer().getServicesManager();
        RegisteredServiceProvider<Economy> existing = services.getRegistration(Economy.class);
        if (existing != null) {
            log.info("event=vault_economy_deferred to={}", existing.getPlugin().getName());
            return;
        }
        services.register(
                Economy.class,
                new NativeVaultEconomy(provider, currency, plugin.getServer(), players, log),
                plugin,
                priority);
        log.info(
                "event=vault_economy_registered currency={} priority={}",
                currency.id().value(),
                priority);
    }

    public static void withdraw(Plugin plugin) {
        Objects.requireNonNull(plugin, "plugin");
        ServicesManager services = plugin.getServer().getServicesManager();
        for (RegisteredServiceProvider<Economy> registration : services.getRegistrations(Economy.class)) {
            if (registration.getPlugin().equals(plugin)) {
                services.unregister(Economy.class, registration.getProvider());
            }
        }
    }
}
