package com.uxplima.uxmessentials.economy.adapter;

import java.util.Objects;
import java.util.Optional;

import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;

import com.uxplima.uxmessentials.economy.adapter.treasury.TreasuryEconomyAdapter;
import com.uxplima.uxmessentials.economy.adapter.vault.VaultEconomyAdapter;
import com.uxplima.uxmessentials.economy.adapter.vault.VaultEconomyPublisher;
import com.uxplima.uxmessentials.economy.application.port.EconomyProvider;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.economy.domain.EconomyMessageKey;
import com.uxplima.uxmessentials.shared.application.port.Logger;
import com.uxplima.uxmessentials.shared.application.port.PlayerLookup;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
final class ForeignEconomyProviders {

    private ForeignEconomyProviders() {}

    static Optional<EconomyProvider> discover(Plugin plugin, CurrencyRegistry currencies, Logger log) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(log, "log");
        Optional<EconomyProvider> treasury = treasury(plugin, currencies, log);
        if (treasury.isPresent()) {
            return treasury;
        }
        return vault(plugin, currencies, log);
    }

    static void publishNative(
            Plugin plugin,
            EconomyProvider provider,
            CurrencyRegistry currencies,
            ServicePriority priority,
            PlayerLookup players,
            Logger log) {
        Objects.requireNonNull(plugin, "plugin");
        if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) {
            log.info("event=vault_economy_not_published reason=vault_absent");
            return;
        }
        VaultEconomyPublisher.publish(plugin, provider, currencies.defaultCurrency(), priority, players, log);
    }

    static void withdrawNative(Plugin plugin) {
        Objects.requireNonNull(plugin, "plugin");
        if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) {
            return;
        }
        VaultEconomyPublisher.withdraw(plugin);
    }

    private static Optional<EconomyProvider> treasury(Plugin plugin, CurrencyRegistry currencies, Logger log) {
        if (plugin.getServer().getPluginManager().getPlugin("Treasury") == null) {
            return Optional.empty();
        }
        RegisteredServiceProvider<me.lokka30.treasury.api.economy.EconomyProvider> rsp = plugin.getServer()
                .getServicesManager()
                .getRegistration(me.lokka30.treasury.api.economy.EconomyProvider.class);
        if (rsp == null) {
            return Optional.empty();
        }
        log.info("consuming foreign Treasury economy from {}", rsp.getPlugin().getName());
        return Optional.of(
                new TreasuryEconomyAdapter(rsp.getProvider(), currencies, EconomyMessageKey.CURRENCY_UNSUPPORTED));
    }

    private static Optional<EconomyProvider> vault(Plugin plugin, CurrencyRegistry currencies, Logger log) {
        if (plugin.getServer().getPluginManager().getPlugin("Vault") == null) {
            return Optional.empty();
        }
        RegisteredServiceProvider<net.milkbowl.vault.economy.Economy> rsp =
                plugin.getServer().getServicesManager().getRegistration(net.milkbowl.vault.economy.Economy.class);
        if (rsp == null) {
            return Optional.empty();
        }
        log.info("consuming foreign Vault economy from {}", rsp.getPlugin().getName());
        java.util.function.Function<PlayerRef, OfflinePlayer> resolve =
                owner -> plugin.getServer().getOfflinePlayer(owner.uuid());
        return Optional.of(new VaultEconomyAdapter(
                rsp.getProvider(), currencies.defaultCurrency(), resolve, EconomyMessageKey.CURRENCY_UNSUPPORTED));
    }
}
